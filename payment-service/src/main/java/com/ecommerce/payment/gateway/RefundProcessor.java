package com.ecommerce.payment.gateway;

import com.ecommerce.payment.client.VendorRefundRequest;
import com.ecommerce.payment.client.VendorRefundResponse;

public interface RefundProcessor {

    VendorRefundResponse refund(VendorRefundRequest request);
}
