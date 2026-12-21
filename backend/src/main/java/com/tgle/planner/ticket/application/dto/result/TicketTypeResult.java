package com.tgle.planner.ticket.application.dto.result;

import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;

public record TicketTypeResult(
        Long publicId,
        String name,
        String description,
        Long price,
        String currency,
        Integer capacity,
        Integer remaining,
        TicketTypeStatus status
) {
}
