package com.tgle.planner.ticket.presentation.dto.request;

import jakarta.validation.constraints.*;

public record PaymentDetailsRequest(

        @NotBlank(message = "Card number is required")
        @Pattern(regexp = "^(?:\\d[ -]?){12,18}\\d$", message = "Card number must be 13 to 19 digits")
        String cardNumber,

        @Min(value = 1, message = "Expiry month must be between 1 and 12")
        @Max(value = 12, message = "Expiry month must be between 1 and 12")
        int expiryMonth,

        @Min(value = 2000, message = "Expiry year must be between 2000 and 2200")
        @Max(value = 2200, message = "Expiry year must be between 2000 and 2200")
        int expiryYear,

        @NotBlank(message = "CVV is required")
        @Pattern(regexp = "^[0-9]{3,4}$", message = "CVV must be 3 or 4 digits")
        String cvv,

        @NotBlank(message = "Cardholder name is required")
        @Size(max = 100, message = "Cardholder name cannot exceed maximum length of 100 characters")
        String cardholderName
) {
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
