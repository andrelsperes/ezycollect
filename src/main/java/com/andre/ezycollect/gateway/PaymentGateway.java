package com.andre.ezycollect.gateway;

public interface PaymentGateway {
    GatewayResponse charge(ChargeRequest request);
}
