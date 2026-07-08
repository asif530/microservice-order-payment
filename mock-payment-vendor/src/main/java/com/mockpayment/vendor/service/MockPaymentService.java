package com.mockpayment.vendor.service;

import com.mockpayment.vendor.dto.ChargeRequest;
import com.mockpayment.vendor.dto.ChargeResponse;
import com.mockpayment.vendor.dto.RefundRequest;
import com.mockpayment.vendor.dto.RefundResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simulates an external payment gateway (Stripe/PayPal style).
 *
 * Test card behavior:
 *   - Ends with 0000  → DECLINED
 *   - Ends with 1111  → INSUFFICIENT_FUNDS
 *   - Ends with 2222  → EXPIRED_CARD
 *   - Ends with 3333  → LIMIT_EXCEEDED (amount > 500 only)
 *   - Amount > 10000  → LIMIT_EXCEEDED
 *   - Everything else → SUCCEEDED
 *
 * Idempotency: same idempotencyKey always returns the same response.
 */
@Service
public class MockPaymentService {

    private static final Logger log = LoggerFactory.getLogger(MockPaymentService.class);

    // In-memory idempotency store (simulate vendor-side deduplication)
    private final Map<String, ChargeResponse> idempotencyCache = new ConcurrentHashMap<>();
    private final Map<String, ChargeResponse> transactionStore = new ConcurrentHashMap<>();

    public ChargeResponse charge(ChargeRequest request) {
        log.info("Processing charge: orderId={}, amount={} {}", request.orderId(), request.amount(), request.currency());

        // Idempotency check
        if (request.idempotencyKey() != null && idempotencyCache.containsKey(request.idempotencyKey())) {
            log.info("Returning cached response for idempotency key: {}", request.idempotencyKey());
            return idempotencyCache.get(request.idempotencyKey());
        }

        ChargeResponse response = buildChargeResponse(request);

        if (request.idempotencyKey() != null) {
            idempotencyCache.put(request.idempotencyKey(), response);
        }
        transactionStore.put(response.transactionId(), response);

        log.info("Charge result: transactionId={}, status={}", response.transactionId(), response.status());
        return response;
    }

    public RefundResponse refund(RefundRequest request) {
        log.info("Processing refund for transaction: {}", request.originalTransactionId());

        ChargeResponse original = transactionStore.get(request.originalTransactionId());
        if (original == null || !"SUCCEEDED".equals(original.status())) {
            return new RefundResponse(
                    UUID.randomUUID().toString(),
                    request.originalTransactionId(),
                    "FAILED",
                    "Original transaction not found or was not successful",
                    request.amount(),
                    Instant.now()
            );
        }

        return new RefundResponse(
                "refund_" + UUID.randomUUID().toString().replace("-", ""),
                request.originalTransactionId(),
                "SUCCEEDED",
                "Refund processed successfully",
                request.amount(),
                Instant.now()
        );
    }

    private ChargeResponse buildChargeResponse(ChargeRequest request) {
        String card = request.cardNumber();
        String last4 = card.substring(card.length() - 4);
        String txnId = "txn_" + UUID.randomUUID().toString().replace("-", "");

        // Simulate decline scenarios based on last 4 digits
        if (last4.equals("0000")) {
            return declined(txnId, request, last4, "DECLINED", "Card was declined by the issuer");
        }
        if (last4.equals("1111")) {
            return declined(txnId, request, last4, "INSUFFICIENT_FUNDS", "Insufficient funds on card");
        }
        if (last4.equals("2222")) {
            return declined(txnId, request, last4, "EXPIRED_CARD", "Card has expired");
        }
        if (last4.equals("3333") || request.amount().compareTo(new java.math.BigDecimal("10000")) > 0) {
            return declined(txnId, request, last4, "LIMIT_EXCEEDED", "Transaction exceeds card limit");
        }

        return new ChargeResponse(
                txnId,
                "SUCCEEDED",
                "Payment processed successfully",
                request.amount(),
                request.currency(),
                last4,
                Instant.now()
        );
    }

    private ChargeResponse declined(String txnId, ChargeRequest request, String last4, String status, String message) {
        return new ChargeResponse(txnId, status, message, request.amount(), request.currency(), last4, Instant.now());
    }
}
