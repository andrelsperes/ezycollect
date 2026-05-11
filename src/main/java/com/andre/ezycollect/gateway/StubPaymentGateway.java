package com.andre.ezycollect.gateway;

import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class StubPaymentGateway implements PaymentGateway {

    @Override
    public GatewayResponse charge(ChargeRequest req) {
        String pan = req.cardNumber();
        if (pan.endsWith("0000")) return new GatewayResponse.Declined("insufficient_funds");
        if (pan.endsWith("0001")) return new GatewayResponse.Declined("card_expired");
        if (pan.endsWith("0002")) return new GatewayResponse.Declined("do_not_honor");

        String token = "tok_" + UUID.randomUUID();
        String last4 = pan.substring(pan.length() - 4);
        return new GatewayResponse.Approved(token, brand(pan), last4);
    }

    private String brand(String pan) {
        if (pan.startsWith("4")) return "VISA";
        if (pan.startsWith("34") || pan.startsWith("37")) return "AMEX";
        if (matchesMasterCard(pan)) return "MASTERCARD";
        return "UNKNOWN";
    }

    private boolean matchesMasterCard(String pan) {
        if (pan.length() < 4) return false;
        String p2 = pan.substring(0, 2);
        int n2 = Integer.parseInt(p2);
        if (n2 >= 51 && n2 <= 55) return true;
        int n4 = Integer.parseInt(pan.substring(0, 4));
        return n4 >= 2221 && n4 <= 2720;
    }
}
