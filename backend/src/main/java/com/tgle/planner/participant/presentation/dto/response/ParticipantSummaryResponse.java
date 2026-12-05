package com.tgle.planner.participant.presentation.dto.response;

import java.time.Instant;

public record ParticipantSummaryResponse(
        Long userPublicId,
        String firstName,
        String lastName,
        Instant joinedAt
) {
}
