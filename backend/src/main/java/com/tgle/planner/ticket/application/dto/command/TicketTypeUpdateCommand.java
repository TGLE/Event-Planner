package com.tgle.planner.ticket.application.dto.command;

import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import org.openapitools.jackson.nullable.JsonNullable;

public record TicketTypeUpdateCommand(
        Long eventPublicId,
        Long ticketTypePublicId,
        Long userId,
        String name,
        JsonNullable<String> description,
        Long price,
        String currency,
        JsonNullable<Integer> capacity,
        TicketTypeStatus status
) {
}
