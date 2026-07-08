package com.ecommerce.payment.client;

import java.math.BigDecimal;

public record VendorChargeRequest(
        BigDecimal amount,
        String currency,
        String cardNumber,
        String cardHolderName,
        String expiryMonth,
        String expiryYear,
        String cvv,
        String idempotencyKey,
        String orderId
) {}
