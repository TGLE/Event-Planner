package com.tgle.planner.ticket.domain.data;

public record TicketCreateData(
        Long ticketTypeId,
        Long pricePaid,
        String currency,
        String paymentReference
) {
    public static TicketCreateData free() {
        return new TicketCreateData(null, null, null, null);
    }
}
