package com.ecommerce.payment.service;

import com.ecommerce.payment.client.*;
import com.ecommerce.payment.domain.entity.Payment;
import com.ecommerce.payment.domain.enums.PaymentStatus;
import com.ecommerce.payment.dto.request.ChargeRequest;
import com.ecommerce.payment.dto.request.RefundRequest;
import com.ecommerce.payment.dto.response.PaymentResponse;
import com.ecommerce.payment.exception.PaymentAlreadyExistsException;
import com.ecommerce.payment.exception.PaymentNotFoundException;
import com.ecommerce.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private final PaymentRepository paymentRepository;
    private final PaymentVendorClient vendorClient;

    public PaymentServiceImpl(PaymentRepository paymentRepository, PaymentVendorClient vendorClient) {
        this.paymentRepository = paymentRepository;
        this.vendorClient = vendorClient;
    }

    @Override
    @Transactional
    public PaymentResponse charge(ChargeRequest request) {
        // Prevent double-charging the same order
        if (request.orderId() != null && paymentRepository.existsByOrderId(request.orderId())) {
            throw new PaymentAlreadyExistsException(request.orderId());
        }

        // 1. Create a PENDING record first — so we have an audit trail even if vendor fails
        Payment payment = Payment.builder()
                .orderId(request.orderId())
                .userId(request.userId())
                .amount(request.amount())
                .currency(request.currency())
                .cardHolderName(request.cardHolderName())
                .lastFourDigits(request.cardNumber().substring(request.cardNumber().length() - 4))
                .status(PaymentStatus.PENDING)
                .build();
        payment = paymentRepository.save(payment);

        // 2. Call the payment vendor
        VendorChargeRequest vendorRequest = new VendorChargeRequest(
                request.amount(),
                request.currency(),
                request.cardNumber(),
                request.cardHolderName(),
                request.expiryMonth(),
                request.expiryYear(),
                request.cvv(),
                payment.getId().toString(),  // use payment ID as idempotency key
                request.orderId() != null ? request.orderId().toString() : null
        );

        VendorChargeResponse vendorResponse = vendorClient.charge(vendorRequest);

        // 3. Update payment record based on vendor response
        payment.setVendorTransactionId(vendorResponse.transactionId());

        if (vendorResponse.isSucceeded()) {
            payment.setStatus(PaymentStatus.COMPLETED);
            log.info("Payment completed: id={}, txn={}", payment.getId(), vendorResponse.transactionId());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setErrorMessage(vendorResponse.status() + ": " + vendorResponse.message());
            log.warn("Payment failed: id={}, reason={}", payment.getId(), vendorResponse.message());
        }

        return PaymentResponse.from(paymentRepository.save(payment));
    }

    @Override
    @Transactional
    public PaymentResponse refund(RefundRequest request) {
        Payment payment = paymentRepository.findById(request.paymentId())
                .orElseThrow(() -> new PaymentNotFoundException(request.paymentId()));

        VendorRefundRequest vendorRequest = new VendorRefundRequest(
                payment.getVendorTransactionId(),
                request.amount(),
                request.reason()
        );

        VendorRefundResponse vendorResponse = vendorClient.refund(vendorRequest);

        if (vendorResponse.isSucceeded()) {
            payment.setStatus(PaymentStatus.REFUNDED);
            log.info("Refund completed: paymentId={}, refundId={}", payment.getId(), vendorResponse.refundId());
        } else {
            payment.setErrorMessage("Refund failed: " + vendorResponse.message());
            log.warn("Refund failed: paymentId={}, reason={}", payment.getId(), vendorResponse.message());
        }

        return PaymentResponse.from(paymentRepository.save(payment));
    }

    @Override
    public PaymentResponse findById(UUID id) {
        return paymentRepository.findById(id)
                .map(PaymentResponse::from)
                .orElseThrow(() -> new PaymentNotFoundException(id));
    }

    @Override
    public PaymentResponse findByOrderId(UUID orderId) {
        return paymentRepository.findByOrderId(orderId)
                .map(PaymentResponse::from)
                .orElseThrow(() -> new PaymentNotFoundException(orderId));
    }
}
