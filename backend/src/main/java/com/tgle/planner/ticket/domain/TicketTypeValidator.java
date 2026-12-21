package com.tgle.planner.ticket.domain;

import com.tgle.planner.core.errorhandling.exception.InvalidTicketTypeException;
import com.tgle.planner.shared.domain.Capacity;

import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class TicketTypeValidator {

    private TicketTypeValidator() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void validatePublicId(Long publicId) {
        if (publicId == null) {
            throw new InvalidTicketTypeException("Public ID is required");
        }
    }

    public static void validateEventId(Long eventId) {
        if (eventId == null) {
            throw new InvalidTicketTypeException("Event ID is required");
        }
    }

    public static void validateName(String name) {
        if (name == null) {
            throw new InvalidTicketTypeException("Name is required");
        }
        if (name.isBlank()) {
            throw new InvalidTicketTypeException("Name cannot be blank");
        }
        if (name.length() > 100) {
            throw new InvalidTicketTypeException("Name cannot exceed maximum length of 100 characters");
        }
    }

    public static void validateDescription(String description) {
        if (description == null) {
            return;
        }
        if (description.isBlank()) {
            throw new InvalidTicketTypeException("Description cannot be blank if provided");
        }
        if (description.length() > 1000) {
            throw new InvalidTicketTypeException("Description cannot exceed maximum length of 1000 characters");
        }
    }

    public static void validatePrice(Long price) {
        if (price == null || price < 0) {
            throw new InvalidTicketTypeException("Price must be zero or positive");
        }
    }

    public static void validateCurrency(String currency) {
        if (currency == null) {
            throw new InvalidTicketTypeException("Currency is required");
        }
        try {
            Currency.getInstance(currency.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InvalidTicketTypeException("Currency must be a valid ISO 4217 code");
        }
    }

    public static Optional<String> checkPriceUnchanged(Long currentPrice, Long newPrice) {
        if (newPrice != null && !Objects.equals(newPrice, currentPrice)) {
            return Optional.of("Price cannot be changed once tickets have been issued");
        }
        return Optional.empty();
    }

    public static Optional<String> checkCurrencyUnchanged(String currentCurrency, String newCurrency) {
        if (newCurrency != null && !newCurrency.equalsIgnoreCase(currentCurrency)) {
            return Optional.of("Currency cannot be changed once tickets have been issued");
        }
        return Optional.empty();
    }

    public static Optional<String> checkCapacityNotBelowSold(Capacity newCapacity, long soldCount) {
        if (newCapacity != null && !newCapacity.isUnlimited() && newCapacity.value() < soldCount) {
            return Optional.of("Capacity cannot be lower than the number of tickets sold");
        }
        return Optional.empty();
    }
}
