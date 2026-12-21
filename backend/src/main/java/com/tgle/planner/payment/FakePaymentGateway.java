package com.tgle.planner.payment;

import com.tgle.planner.core.errorhandling.exception.PaymentDeclinedException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class FakePaymentGateway implements PaymentGateway {

    @Override
    public PaymentReceipt charge(PaymentRequest request) {
        String number = request.details().cardNumber().replaceAll("\\D", "");
        if (number.equals("4000000000000002")) {
            throw new PaymentDeclinedException("The card was declined");
        }
        return new PaymentReceipt("fake_" + UUID.randomUUID());
    }
}
