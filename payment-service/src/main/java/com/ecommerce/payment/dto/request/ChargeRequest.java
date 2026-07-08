package com.ecommerce.payment.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record ChargeRequest(

        UUID orderId,

        @NotNull(message = "User ID is required")
        UUID userId,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 8, fraction = 2)
        BigDecimal amount,

        @NotBlank(message = "Currency is required")
        @Size(min = 3, max = 3)
        String currency,

        @NotBlank(message = "Card number is required")
        @Pattern(regexp = "\\d{13,19}", message = "Invalid card number")
        String cardNumber,

        @NotBlank(message = "Card holder name is required")
        String cardHolderName,

        @NotBlank(message = "Expiry month is required")
        @Pattern(regexp = "0[1-9]|1[0-2]")
        String expiryMonth,

        @NotBlank(message = "Expiry year is required")
        @Pattern(regexp = "\\d{4}")
        String expiryYear,

        @NotBlank(message = "CVV is required")
        @Pattern(regexp = "\\d{3,4}")
        String cvv
) {}
