package com.andre.ezycollect.gateway;

public sealed interface GatewayResponse {
    record Approved(String token, String brand, String last4) implements GatewayResponse {}
    record Declined(String reason) implements GatewayResponse {}
}
