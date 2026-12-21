package com.tgle.planner.payment;

import com.tgle.planner.core.errorhandling.exception.InvalidPaymentDetailsException;

public record PaymentDetails(
        String cardNumber,
        int expiryMonth,
        int expiryYear,
        String cvv,
        String cardholderName
) {
    private static final String CARD_NUMBER_PATTERN = "^(?:\\d[ -]?){12,18}\\d$";
    private static final String CVV_PATTERN = "^[0-9]{3,4}$";

    public PaymentDetails {
        if (cardNumber == null || cardNumber.isBlank()) {
            throw new InvalidPaymentDetailsException("Card number is required");
        }
        if (!cardNumber.matches(CARD_NUMBER_PATTERN)) {
            throw new InvalidPaymentDetailsException("Card number must be 13 to 19 digits");
        }
        if (expiryMonth < 1 || expiryMonth > 12) {
            throw new InvalidPaymentDetailsException("Expiry month must be between 1 and 12");
        }
        if (expiryYear < 2000 || expiryYear > 2200) {
            throw new InvalidPaymentDetailsException("Expiry year must be between 2000 and 2200");
        }
        if (cvv == null || cvv.isBlank()) {
            throw new InvalidPaymentDetailsException("CVV is required");
        }
        if (!cvv.matches(CVV_PATTERN)) {
            throw new InvalidPaymentDetailsException("CVV must be between 3 or 4 digits");
        }
        if (cardholderName == null || cardholderName.isBlank()) {
            throw new InvalidPaymentDetailsException("Cardholder name is required");
        }
        if (cardholderName.length() > 100) {
            throw new InvalidPaymentDetailsException("ardholder name cannot exceed maximum length of 100 characters");
        }
    }

    @Override
    public String toString() {
        return "PaymentDetails[****" + last4() + "]";
    }

    private String last4() {
        if (cardNumber == null) {
            return "";
        }
        String digits = cardNumber.replaceAll("\\D", "");
        return digits.substring(Math.max(0, digits.length() - 4));
    }
}
