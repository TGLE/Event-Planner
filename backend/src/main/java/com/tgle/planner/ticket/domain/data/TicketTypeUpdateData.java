package com.tgle.planner.ticket.domain.data;

import com.tgle.planner.shared.domain.Capacity;
import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import org.openapitools.jackson.nullable.JsonNullable;

public record TicketTypeUpdateData(
        String name,
        JsonNullable<String> description,
        Long price,
        String currency,
        JsonNullable<Capacity> capacity,
        TicketTypeStatus status
) {
}
