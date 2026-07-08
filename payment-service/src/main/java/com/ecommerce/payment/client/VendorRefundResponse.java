package com.ecommerce.payment.client;

import java.math.BigDecimal;
import java.time.Instant;

public record VendorRefundResponse(
        String refundId,
        String originalTransactionId,
        String status,
        String message,
        BigDecimal amount,
        Instant processedAt
) {
    public boolean isSucceeded() {
        return "SUCCEEDED".equals(status);
    }
}
