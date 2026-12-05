package com.tgle.planner.event.application.dto;

import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.infrastructure.persistence.projections.PublicEventSummary;

public record PublicEventSummaryView(
        PublicEventSummary summary,
        EventRole role
) {
}
