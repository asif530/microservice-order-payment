package com.mockpayment.vendor.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record RefundResponse(
        String refundId,
        String originalTransactionId,
        String status,   // SUCCEEDED, FAILED
        String message,
        BigDecimal amount,
        Instant processedAt
) {}
