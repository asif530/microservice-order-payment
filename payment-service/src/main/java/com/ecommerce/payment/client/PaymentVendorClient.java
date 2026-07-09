package com.ecommerce.payment.client;

import com.ecommerce.payment.gateway.ChargeProcessor;
import com.ecommerce.payment.gateway.PaymentGateway;
import com.ecommerce.payment.gateway.RefundProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class PaymentVendorClient implements PaymentGateway, ChargeProcessor, RefundProcessor {

    private static final Logger log = LoggerFactory.getLogger(PaymentVendorClient.class);

    private final RestClient restClient;
    private final String apiKey;

    public PaymentVendorClient(
            RestClient paymentVendorRestClient,
            @Value("${payment.vendor.api-key:mock-api-key-dev-only}") String apiKey) {
        this.restClient = paymentVendorRestClient;
        this.apiKey = apiKey;
    }

    public VendorChargeResponse charge(VendorChargeRequest request) {
        log.info("Calling payment vendor for orderId={}, amount={}", request.orderId(), request.amount());
        try {
            return restClient.post()
                    .uri("/v1/charges")
                    .header("X-Api-Key", apiKey)
                    .body(request)
                    .retrieve()
                    .onStatus(status -> status == HttpStatus.PAYMENT_REQUIRED, (req, res) -> {
                        // vendor returns 402 for declined cards — not an exception, normal flow
                    })
                    .body(VendorChargeResponse.class);
        } catch (HttpClientErrorException.Unauthorized e) {
            log.error("Payment vendor rejected API key");
            throw new PaymentVendorException("Payment vendor authentication failed");
        } catch (RestClientException e) {
            log.error("Payment vendor communication failure: {}", e.getMessage());
            throw new PaymentVendorException("Payment vendor is unavailable: " + e.getMessage());
        }
    }

    public VendorRefundResponse refund(VendorRefundRequest request) {
        log.info("Calling payment vendor for refund of transaction={}", request.originalTransactionId());
        try {
            return restClient.post()
                    .uri("/v1/refunds")
                    .header("X-Api-Key", apiKey)
                    .body(request)
                    .retrieve()
                    .body(VendorRefundResponse.class);
        } catch (RestClientException e) {
            log.error("Payment vendor refund failure: {}", e.getMessage());
            throw new PaymentVendorException("Refund failed: " + e.getMessage());
        }
    }
}
