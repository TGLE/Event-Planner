package com.tgle.planner.ticket.presentation.dto.request;

import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;

public record TicketTypeSearchRequest(
        TicketTypeStatus status
) {
}
