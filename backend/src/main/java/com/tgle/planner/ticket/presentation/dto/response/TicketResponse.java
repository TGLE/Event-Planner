package com.tgle.planner.ticket.presentation.dto.response;

import java.time.Instant;

public record TicketResponse(
        String checkInToken,
        Long ticketTypePublicId,
        String ticketTypeName,
        Long pricePaid,
        String currency,
        Instant checkedInAt
) {
}
