package com.tgle.planner.participant.domain.criteria;

import com.tgle.planner.event.domain.criteria.EventSortOption;

public record ParticipationSearchCriteria(
        EventSortOption sortOption
) {
}
