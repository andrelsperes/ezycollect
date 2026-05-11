package com.andre.ezycollect.common;

public class GatewayDeclinedException extends RuntimeException {
    private final String reason;
    public GatewayDeclinedException(String reason) {
        super("Gateway declined: " + reason);
        this.reason = reason;
    }
    public String getReason() { return reason; }
}
