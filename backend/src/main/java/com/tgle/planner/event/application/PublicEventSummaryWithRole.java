package com.tgle.planner.event.application;

import com.tgle.planner.event.application.projections.PublicEventSummary;
import com.tgle.planner.event.domain.enums.EventRole;

public record PublicEventSummaryWithRole(
        PublicEventSummary summary,
        EventRole role,
        boolean bookmarked
) {
}
