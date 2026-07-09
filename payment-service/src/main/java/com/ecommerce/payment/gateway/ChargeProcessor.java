package com.ecommerce.payment.gateway;

import com.ecommerce.payment.client.VendorChargeRequest;
import com.ecommerce.payment.client.VendorChargeResponse;

public interface ChargeProcessor {

    VendorChargeResponse charge(VendorChargeRequest request);
}
