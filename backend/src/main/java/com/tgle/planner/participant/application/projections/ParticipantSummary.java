package com.tgle.planner.participant.application.projections;

import java.time.Instant;

public record ParticipantSummary(
        Long userPublicId,
        String firstName,
        String lastName,
        Instant joinedAt
) {
}
