package com.ecommerce.payment.gateway;

import com.ecommerce.payment.client.VendorChargeRequest;
import com.ecommerce.payment.client.VendorChargeResponse;
import com.ecommerce.payment.client.VendorRefundRequest;
import com.ecommerce.payment.client.VendorRefundResponse;

public interface PaymentGateway {

    VendorChargeResponse charge(VendorChargeRequest request);

    VendorRefundResponse refund(VendorRefundRequest request);
}
