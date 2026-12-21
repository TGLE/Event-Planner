package com.tgle.planner.ticket.application.dto.result;

import org.jspecify.annotations.Nullable;

import java.time.Instant;

public record TicketResult(
        String checkInToken,
        @Nullable Long ticketTypePublicId,
        @Nullable String ticketTypeName,
        @Nullable Long pricePaid,
        @Nullable String currency,
        @Nullable Instant checkedInAt
) {
}
