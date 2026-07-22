package com.ecommerce.payment.gateway.example;

import com.ecommerce.payment.client.VendorChargeRequest;
import com.ecommerce.payment.client.VendorChargeResponse;
import com.ecommerce.payment.client.VendorRefundRequest;
import com.ecommerce.payment.client.VendorRefundResponse;
import com.ecommerce.payment.gateway.PaymentGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

import java.time.Instant;

/**
 * Stripe implementation of PaymentGateway.
 *
 * This is an example showing how PaymentGateway abstraction enables
 * multi-vendor support without changing business logic.
 *
 * To use this instead of PaymentVendorClient:
 * 1. Implement full Stripe API integration
 * 2. Update configuration to inject this bean instead
 * 3. No changes needed to PaymentServiceImpl or PaymentOrchestrator
 */
public class StripePaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(StripePaymentGateway.class);

    private final RestClient restClient;
    private final String apiKey;

    public StripePaymentGateway(RestClient stripeRestClient, String apiKey) {
        this.restClient = stripeRestClient;
        this.apiKey = apiKey;
    }

    @Override
    public VendorChargeResponse charge(VendorChargeRequest request) {
        log.info("Processing Stripe charge: amount={}, orderId={}", request.amount(), request.orderId());

        // Implementation would call Stripe API
        // POST https://api.stripe.com/v1/payment_intents
        // with proper authentication and request mapping

        // Placeholder response
        return new VendorChargeResponse(
            "pi_" + System.nanoTime(),
            "SUCCEEDED",
            "Stripe payment successful",
            request.amount(),
            request.currency(),
            request.cardNumber().substring(request.cardNumber().length() - 4),
            Instant.now()
        );
    }

    @Override
    public VendorRefundResponse refund(VendorRefundRequest request) {
        log.info("Processing Stripe refund: originalTxn={}, amount={}",
                 request.originalTransactionId(), request.amount());

        // Implementation would call Stripe API
        // POST https://api.stripe.com/v1/refunds
        // with proper authentication and request mapping

        // Placeholder response
        return new VendorRefundResponse(
            "re_" + System.nanoTime(),
            request.originalTransactionId(),
            "SUCCEEDED",
            "Stripe refund successful",
            request.amount(),
            Instant.now()
        );
    }
}
