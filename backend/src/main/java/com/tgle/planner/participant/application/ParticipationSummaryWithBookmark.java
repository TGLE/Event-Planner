package com.tgle.planner.participant.application;

import com.tgle.planner.participant.application.projections.ParticipationSummary;

public record ParticipationSummaryWithBookmark(
        ParticipationSummary summary,
        boolean bookmarked
) {
}
