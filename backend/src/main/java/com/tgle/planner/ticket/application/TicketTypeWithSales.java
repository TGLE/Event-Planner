package com.tgle.planner.ticket.application;

import com.tgle.planner.ticket.domain.model.TicketType;

public record TicketTypeWithSales(
        TicketType ticketType,
        long soldCount
) {
    public Integer getRemaining() {
        return ticketType.remaining(soldCount);
    }
}
