package com.andre.ezycollect.gateway;

public record ChargeRequest(
    String cardNumber, String firstName, String lastName, String zipCode
) {}
