package com.ecommerce.payment.dto.response;

import com.ecommerce.payment.domain.entity.Payment;
import com.ecommerce.payment.domain.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID orderId,
        UUID userId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String vendorTransactionId,
        String errorMessage,
        String lastFourDigits,
        String cardHolderName,
        Instant createdAt,
        Instant updatedAt
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrderId(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getVendorTransactionId(),
                payment.getErrorMessage(),
                payment.getLastFourDigits(),
                payment.getCardHolderName(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}
