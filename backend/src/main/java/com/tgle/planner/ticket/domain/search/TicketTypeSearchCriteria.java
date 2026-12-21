package com.tgle.planner.ticket.domain.search;

import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;

public record TicketTypeSearchCriteria(
        TicketTypeStatus status
) {
}
