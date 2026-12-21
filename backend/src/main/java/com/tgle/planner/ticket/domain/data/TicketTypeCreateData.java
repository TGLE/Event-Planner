package com.tgle.planner.ticket.domain.data;

import com.tgle.planner.shared.domain.Capacity;

public record TicketTypeCreateData(
        String name,
        String description,
        Long price,
        String currency,
        Capacity capacity
) {
}
