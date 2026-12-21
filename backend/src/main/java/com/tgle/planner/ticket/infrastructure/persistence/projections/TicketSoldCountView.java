package com.tgle.planner.ticket.infrastructure.persistence.projections;

public record TicketSoldCountView(
        Long ticketTypeId,
        long soldCount
) {
}
