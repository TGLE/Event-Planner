package com.tgle.planner.event.application;

import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.application.projections.PublicEventSummary;

public record PublicEventSummaryWithRole(
        PublicEventSummary summary,
        EventRole role
) {
}
