package com.mockpayment.vendor.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ChargeResponse(
        String transactionId,
        String status,           // SUCCEEDED, DECLINED, INSUFFICIENT_FUNDS, LIMIT_EXCEEDED, EXPIRED_CARD
        String message,
        BigDecimal amount,
        String currency,
        String last4,
        Instant processedAt
) {}
