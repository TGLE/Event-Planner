package com.tgle.planner.ticket.domain;

import com.tgle.planner.core.errorhandling.exception.InvalidTicketException;
import com.tgle.planner.payment.PaymentDetails;
import org.jspecify.annotations.Nullable;

public record TicketPurchase(
        @Nullable Long ticketTypePublicId,
        @Nullable PaymentDetails payment
) {
    public static TicketPurchase none() {
        return new TicketPurchase(null, null);
    }

    public void ensureValidForFreeEvent() {
        if (ticketTypePublicId != null || payment != null) {
            throw new InvalidTicketException("Free events don't take a ticket type or payment");
        }
    }

    public void ensureValidForTicketedEvent() {
        if (ticketTypePublicId == null) {
            throw new InvalidTicketException("Ticket type is required");
        }
        if (payment == null) {
            throw new InvalidTicketException("Payment details are required");
        }
    }
}
