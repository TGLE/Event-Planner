package com.tgle.planner.ticket.application.event;

public record TicketPurchasedEvent(
        Long eventPublicId,
        String eventTitle,
        String ticketTypeName,
        Long buyerId,
        Long organizerId
) {
}
