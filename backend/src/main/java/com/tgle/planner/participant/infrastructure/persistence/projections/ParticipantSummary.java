package com.tgle.planner.participant.infrastructure.persistence.projections;

import java.time.Instant;

public record ParticipantSummary(
        Long userPublicId,
        String firstName,
        String lastName,
        Instant joinedAt
) {
}
