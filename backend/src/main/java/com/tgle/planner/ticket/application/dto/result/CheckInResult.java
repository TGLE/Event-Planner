package com.tgle.planner.ticket.application.dto.result;

import org.jspecify.annotations.Nullable;

import java.time.Instant;

public record CheckInResult(
        Instant checkedInAt,
        String firstName,
        String lastName,
        @Nullable String ticketTypeName
) {
}
