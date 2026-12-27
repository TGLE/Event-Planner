package com.tgle.planner.participant.presentation.dto.request;

import com.tgle.planner.event.domain.criteria.EventSortOption;

public record ParticipationSearchRequest(
        EventSortOption sortOption
) {
}
