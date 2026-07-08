package com.mockpayment.vendor.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ChargeRequest(

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        BigDecimal amount,

        @NotBlank(message = "Currency is required")
        @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
        String currency,

        @NotBlank(message = "Card number is required")
        @Pattern(regexp = "\\d{13,19}", message = "Card number must be 13-19 digits")
        String cardNumber,

        @NotBlank(message = "Card holder name is required")
        String cardHolderName,

        @NotBlank(message = "Expiry month is required")
        @Pattern(regexp = "0[1-9]|1[0-2]", message = "Expiry month must be MM format")
        String expiryMonth,

        @NotBlank(message = "Expiry year is required")
        @Pattern(regexp = "\\d{4}", message = "Expiry year must be YYYY format")
        String expiryYear,

        @NotBlank(message = "CVV is required")
        @Pattern(regexp = "\\d{3,4}", message = "CVV must be 3 or 4 digits")
        String cvv,

        // Optional idempotency key — same key = same response (prevents double charge)
        String idempotencyKey,

        String orderId
) {}
