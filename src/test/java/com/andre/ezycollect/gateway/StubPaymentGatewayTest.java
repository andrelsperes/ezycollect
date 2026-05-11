package com.andre.ezycollect.gateway;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StubPaymentGatewayTest {

    private final StubPaymentGateway gateway = new StubPaymentGateway();

    @Test void approvesVisa() {
        GatewayResponse r = gateway.charge(req("4111111111111111"));
        assertInstanceOf(GatewayResponse.Approved.class, r);
        var a = (GatewayResponse.Approved) r;
        assertEquals("VISA", a.brand());
        assertEquals("1111", a.last4());
        assertTrue(a.token().startsWith("tok_"));
    }

    @Test void approvesMastercard() {
        var a = (GatewayResponse.Approved) gateway.charge(req("5555555555554444"));
        assertEquals("MASTERCARD", a.brand());
    }

    @Test void approvesAmex() {
        var a = (GatewayResponse.Approved) gateway.charge(req("378282246310005"));
        assertEquals("AMEX", a.brand());
    }

    @Test void declinesInsufficientFunds() {
        var d = (GatewayResponse.Declined) gateway.charge(req("4111111111110000"));
        assertEquals("insufficient_funds", d.reason());
    }

    @Test void declinesCardExpired() {
        var d = (GatewayResponse.Declined) gateway.charge(req("4111111111110001"));
        assertEquals("card_expired", d.reason());
    }

    @Test void declinesDoNotHonor() {
        var d = (GatewayResponse.Declined) gateway.charge(req("4111111111110002"));
        assertEquals("do_not_honor", d.reason());
    }

    @Test void unknownBrand() {
        var a = (GatewayResponse.Approved) gateway.charge(req("9999999999999995"));
        assertEquals("UNKNOWN", a.brand());
    }

    private ChargeRequest req(String pan) {
        return new ChargeRequest(pan, "Andre", "Peres", "01310-100");
    }
}
