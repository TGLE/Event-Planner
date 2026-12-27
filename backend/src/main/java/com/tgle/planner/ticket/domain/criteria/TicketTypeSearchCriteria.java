package com.tgle.planner.ticket.domain.criteria;

import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;

public record TicketTypeSearchCriteria(
        TicketTypeStatus status
) {
}
