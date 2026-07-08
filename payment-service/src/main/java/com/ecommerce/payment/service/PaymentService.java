package com.ecommerce.payment.service;

import com.ecommerce.payment.dto.request.ChargeRequest;
import com.ecommerce.payment.dto.request.RefundRequest;
import com.ecommerce.payment.dto.response.PaymentResponse;

import java.util.UUID;

public interface PaymentService {

    PaymentResponse charge(ChargeRequest request);

    PaymentResponse refund(RefundRequest request);

    PaymentResponse findById(UUID id);

    PaymentResponse findByOrderId(UUID orderId);
}
