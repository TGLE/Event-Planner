package com.tgle.planner.payment;

public record PaymentRequest(
        long amount,
        String currency,
        PaymentDetails details
) {
}
