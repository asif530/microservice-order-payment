package com.ecommerce.payment.gateway.example;

import com.ecommerce.payment.client.VendorChargeRequest;
import com.ecommerce.payment.client.VendorChargeResponse;
import com.ecommerce.payment.client.VendorRefundRequest;
import com.ecommerce.payment.client.VendorRefundResponse;
import com.ecommerce.payment.gateway.PaymentGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Mock implementation of PaymentGateway for testing/development.
 * Supports test card numbers with predefined behaviors.
 *
 * Test cards:
 * - Last 4: 0000 → DECLINED
 * - Last 4: 1111 → INSUFFICIENT_FUNDS
 * - Last 4: 2222 → EXPIRED_CARD
 * - Last 4: 3333 → LIMIT_EXCEEDED (also for amounts > $10,000)
 * - Others → SUCCEEDED
 */
public class MockPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(MockPaymentGateway.class);

    private final ConcurrentMap<String, VendorChargeResponse> idempotencyCache = new ConcurrentHashMap<>();

    @Override
    public VendorChargeResponse charge(VendorChargeRequest request) {
        String idempotencyKey = request.idempotencyKey();

        if (idempotencyCache.containsKey(idempotencyKey)) {
            log.info("Returning cached response for idempotency key: {}", idempotencyKey);
            return idempotencyCache.get(idempotencyKey);
        }

        String last4 = request.cardNumber().substring(request.cardNumber().length() - 4);
        String status;
        String message;

        if ("0000".equals(last4)) {
            status = "DECLINED";
            message = "Card declined";
        } else if ("1111".equals(last4)) {
            status = "INSUFFICIENT_FUNDS";
            message = "Insufficient funds";
        } else if ("2222".equals(last4)) {
            status = "EXPIRED_CARD";
            message = "Card expired";
        } else if ("3333".equals(last4) || request.amount().compareTo(new BigDecimal("10000")) > 0) {
            status = "LIMIT_EXCEEDED";
            message = "Transaction limit exceeded";
        } else {
            status = "SUCCEEDED";
            message = "Payment processed successfully";
        }

        VendorChargeResponse response = new VendorChargeResponse(
            UUID.randomUUID().toString(),
            status,
            message,
            request.amount(),
            request.currency(),
            last4,
            Instant.now()
        );

        idempotencyCache.put(idempotencyKey, response);
        log.info("Mock charge processed: status={}, amount={}", status, request.amount());
        return response;
    }

    @Override
    public VendorRefundResponse refund(VendorRefundRequest request) {
        VendorRefundResponse response = new VendorRefundResponse(
            UUID.randomUUID().toString(),
            request.originalTransactionId(),
            "SUCCEEDED",
            "Refund processed successfully",
            request.amount(),
            Instant.now()
        );
        log.info("Mock refund processed: refundId={}, amount={}", response.refundId(), request.amount());
        return response;
    }
}
