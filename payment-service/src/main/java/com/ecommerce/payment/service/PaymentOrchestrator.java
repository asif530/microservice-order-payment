package com.ecommerce.payment.service;

import com.ecommerce.payment.client.VendorChargeRequest;
import com.ecommerce.payment.client.VendorChargeResponse;
import com.ecommerce.payment.client.VendorRefundRequest;
import com.ecommerce.payment.client.VendorRefundResponse;
import com.ecommerce.payment.domain.entity.Payment;
import com.ecommerce.payment.domain.enums.PaymentStatus;
import com.ecommerce.payment.dto.request.ChargeRequest;
import com.ecommerce.payment.dto.request.RefundRequest;
import com.ecommerce.payment.exception.PaymentAlreadyExistsException;
import com.ecommerce.payment.exception.PaymentNotFoundException;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@Transactional
public class PaymentOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(PaymentOrchestrator.class);

    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;

    public PaymentOrchestrator(PaymentRepository paymentRepository, PaymentGateway paymentGateway) {
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
    }

    public Payment executeCharge(ChargeRequest request) {
        if (request.orderId() != null && paymentRepository.existsByOrderId(request.orderId())) {
            throw new PaymentAlreadyExistsException(request.orderId());
        }

        // Step 1: Create PENDING record for audit trail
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

        // Step 2: Call payment gateway
        VendorChargeRequest vendorRequest = new VendorChargeRequest(
                request.amount(),
                request.currency(),
                request.cardNumber(),
                request.cardHolderName(),
                request.expiryMonth(),
                request.expiryYear(),
                request.cvv(),
                payment.getId().toString(),
                request.orderId() != null ? request.orderId().toString() : null
        );

        VendorChargeResponse vendorResponse = paymentGateway.charge(vendorRequest);

        // Step 3: Update payment record based on gateway response
        payment.setVendorTransactionId(vendorResponse.transactionId());

        if (vendorResponse.isSucceeded()) {
            payment.setStatus(PaymentStatus.COMPLETED);
            log.info("Payment completed: id={}, txn={}", payment.getId(), vendorResponse.transactionId());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setErrorMessage(vendorResponse.status() + ": " + vendorResponse.message());
            log.warn("Payment failed: id={}, reason={}", payment.getId(), vendorResponse.message());
        }

        return paymentRepository.save(payment);
    }

    public Payment executeRefund(RefundRequest request) {
        Payment payment = paymentRepository.findById(request.paymentId())
                .orElseThrow(() -> new PaymentNotFoundException(request.paymentId()));

        VendorRefundRequest vendorRequest = new VendorRefundRequest(
                payment.getVendorTransactionId(),
                request.amount(),
                request.reason()
        );

        VendorRefundResponse vendorResponse = paymentGateway.refund(vendorRequest);

        if (vendorResponse.isSucceeded()) {
            payment.setStatus(PaymentStatus.REFUNDED);
            log.info("Refund completed: paymentId={}, refundId={}", payment.getId(), vendorResponse.refundId());
        } else {
            payment.setErrorMessage("Refund failed: " + vendorResponse.message());
            log.warn("Refund failed: paymentId={}, reason={}", payment.getId(), vendorResponse.message());
        }

        return paymentRepository.save(payment);
    }
}
