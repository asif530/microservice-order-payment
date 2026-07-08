package com.mockpayment.vendor.controller;

import com.mockpayment.vendor.dto.ChargeRequest;
import com.mockpayment.vendor.dto.ChargeResponse;
import com.mockpayment.vendor.dto.RefundRequest;
import com.mockpayment.vendor.dto.RefundResponse;
import com.mockpayment.vendor.service.MockPaymentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Simulates an external payment vendor REST API.
 *
 * Auth: real vendors use API keys in headers. We validate the X-Api-Key header.
 */
@RestController
@RequestMapping("/v1")
public class VendorController {

    private static final Logger log = LoggerFactory.getLogger(VendorController.class);
    private static final String API_KEY_HEADER = "X-Api-Key";

    private final MockPaymentService paymentService;

    public VendorController(MockPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/charges")
    public ResponseEntity<ChargeResponse> charge(
            @RequestHeader(API_KEY_HEADER) String apiKey,
            @Valid @RequestBody ChargeRequest request) {

        if (!isValidApiKey(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        ChargeResponse response = paymentService.charge(request);
        HttpStatus status = "SUCCEEDED".equals(response.status()) ? HttpStatus.OK : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(status).body(response);
    }

    @PostMapping("/refunds")
    public ResponseEntity<RefundResponse> refund(
            @RequestHeader(API_KEY_HEADER) String apiKey,
            @Valid @RequestBody RefundRequest request) {

        if (!isValidApiKey(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        RefundResponse response = paymentService.refund(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Mock Payment Vendor is running");
    }

    private boolean isValidApiKey(String apiKey) {
        // Accept any non-blank key in dev mode
        // In a real vendor, this would validate against a stored API key
        return apiKey != null && !apiKey.isBlank();
    }
}
