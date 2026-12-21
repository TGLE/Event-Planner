package com.tgle.planner.ticket.presentation.dto.response;

import java.time.Instant;

public record CheckInResponse(
        Instant checkedInAt,
        String firstName,
        String lastName,
        String ticketTypeName
) {
}
