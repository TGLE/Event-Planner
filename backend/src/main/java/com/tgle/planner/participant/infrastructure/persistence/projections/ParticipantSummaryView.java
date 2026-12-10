package com.tgle.planner.participant.infrastructure.persistence.projections;

import java.time.Instant;

public record ParticipantSummaryView(
        Long userPublicId,
        String userFirstName,
        String userLastName,
        Instant createdAt
) {
}
