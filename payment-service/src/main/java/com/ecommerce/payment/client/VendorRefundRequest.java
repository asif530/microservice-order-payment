package com.ecommerce.payment.client;

import java.math.BigDecimal;

public record VendorRefundRequest(
        String originalTransactionId,
        BigDecimal amount,
        String reason
) {}
