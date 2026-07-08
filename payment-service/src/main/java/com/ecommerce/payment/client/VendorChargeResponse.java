package com.ecommerce.payment.client;

import java.math.BigDecimal;
import java.time.Instant;

public record VendorChargeResponse(
        String transactionId,
        String status,
        String message,
        BigDecimal amount,
        String currency,
        String last4,
        Instant processedAt
) {
    public boolean isSucceeded() {
        return "SUCCEEDED".equals(status);
    }
}
