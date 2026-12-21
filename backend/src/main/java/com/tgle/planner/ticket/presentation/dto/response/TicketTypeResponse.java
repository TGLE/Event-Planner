package com.tgle.planner.ticket.presentation.dto.response;

import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;

public record TicketTypeResponse(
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
