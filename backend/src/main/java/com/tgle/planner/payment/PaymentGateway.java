package com.tgle.planner.payment;

public interface PaymentGateway {
    PaymentReceipt charge(PaymentRequest request);
}
