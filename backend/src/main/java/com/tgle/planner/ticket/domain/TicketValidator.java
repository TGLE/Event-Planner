package com.tgle.planner.ticket.domain;

import com.tgle.planner.core.errorhandling.exception.InvalidTicketException;

import java.util.Currency;
import java.util.Locale;

public final class TicketValidator {

    private TicketValidator() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void validateEventId(Long eventId) {
        if (eventId == null) {
            throw new InvalidTicketException("Event ID is required");
        }
    }

    public static void validateUserId(Long userId) {
        if (userId == null) {
            throw new InvalidTicketException("User ID is required");
        }
    }

    public static void validateCheckInToken(String checkInToken) {
        if (checkInToken == null) {
            throw new InvalidTicketException("Check-in token is required");
        }
        if (checkInToken.isBlank()) {
            throw new InvalidTicketException("Check-in cannot be blank");
        }
    }

    public static void validatePayment(Long ticketTypeId, Long pricePaid, String currency, String paymentReference) {
        validatePricePaid(pricePaid);
        validateCurrency(currency);
        validatePaymentReference(paymentReference);

        if (ticketTypeId == null) {
            validateFreeEventTicket(pricePaid, currency, paymentReference);
            return;
        }
        validateTicketTypePurchase(pricePaid, currency, paymentReference);
    }

    private static void validatePricePaid(Long pricePaid) {
        if (pricePaid != null && pricePaid < 0) {
            throw new InvalidTicketException("Price paid cannot be negative");
        }
    }

    private static void validateCurrency(String currency) {
        if (currency == null) {
            return;
        }
        try {
            Currency.getInstance(currency.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InvalidTicketException("Currency must be a valid ISO 4217 code");
        }
    }

    private static void validatePaymentReference(String paymentReference) {
        if (paymentReference != null && paymentReference.isBlank()) {
            throw new InvalidTicketException("Payment reference cannot be blank");
        }
    }

    private static void validateFreeEventTicket(Long pricePaid, String currency, String paymentReference) {
        if (pricePaid != null || currency != null || paymentReference != null) {
            throw new InvalidTicketException("Free event tickets cannot have purchase details");
        }
    }

    private static void validateTicketTypePurchase(Long pricePaid, String currency, String paymentReference) {
        if (pricePaid == null || currency == null) {
            throw new InvalidTicketException("Ticket type purchases require a price and currency");
        }

        if (pricePaid == 0 && paymentReference != null) {
            throw new InvalidTicketException("Free ticket types cannot have a payment reference");
        }

        if (pricePaid > 0 && paymentReference == null) {
            throw new InvalidTicketException("Paid tickets require a payment reference");
        }
    }
}
