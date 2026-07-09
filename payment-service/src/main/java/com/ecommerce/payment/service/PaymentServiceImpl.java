package com.ecommerce.payment.service;

import com.ecommerce.payment.domain.entity.Payment;
import com.ecommerce.payment.dto.request.ChargeRequest;
import com.ecommerce.payment.dto.request.RefundRequest;
import com.ecommerce.payment.dto.response.PaymentResponse;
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
    private final PaymentOrchestrator paymentOrchestrator;

    public PaymentServiceImpl(PaymentRepository paymentRepository, PaymentOrchestrator paymentOrchestrator) {
        this.paymentRepository = paymentRepository;
        this.paymentOrchestrator = paymentOrchestrator;
    }

    @Override
    @Transactional
    public PaymentResponse charge(ChargeRequest request) {
        Payment payment = paymentOrchestrator.executeCharge(request);
        return PaymentResponse.from(payment);
    }

    @Override
    @Transactional
    public PaymentResponse refund(RefundRequest request) {
        Payment payment = paymentOrchestrator.executeRefund(request);
        return PaymentResponse.from(payment);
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
