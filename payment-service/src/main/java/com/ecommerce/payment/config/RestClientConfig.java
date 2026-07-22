package com.ecommerce.payment.config;

import com.ecommerce.payment.client.PaymentVendorClient;
import com.ecommerce.payment.gateway.PaymentGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Value("${payment.vendor.url:http://localhost:8099}")
    private String vendorUrl;

    @Value("${payment.vendor.connect-timeout:3s}")
    private Duration connectTimeout;

    @Value("${payment.vendor.read-timeout:5s}")
    private Duration readTimeout;

    @Bean
    public RestClient paymentVendorRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) connectTimeout.toMillis());
        factory.setReadTimeout((int) readTimeout.toMillis());

        return RestClient.builder()
                .baseUrl(vendorUrl)
                .requestFactory(factory)
                .defaultHeader("Content-Type", "application/json")
                .defaultHeader("Accept", "application/json")
                .build();
    }

    @Bean
    public PaymentGateway paymentGateway(PaymentVendorClient vendorClient) {
        return vendorClient;
    }
}
