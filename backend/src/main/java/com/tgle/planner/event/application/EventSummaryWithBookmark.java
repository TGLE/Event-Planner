package com.tgle.planner.event.application;

import com.tgle.planner.event.application.projections.EventSummary;

public record EventSummaryWithBookmark(
        EventSummary summary,
        boolean bookmarked
) {
}
