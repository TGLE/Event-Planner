package com.tgle.planner.user.infrastructure.persistence.projections;

public record PublicUserSummaryView(
        Long publicId,
        String firstName,
        String lastName
) {
}
