package com.tgle.planner.participant.domain.search;

import com.tgle.planner.event.domain.search.EventSortOption;

public record ParticipationSearchCriteria(
        EventSortOption sortOption
) {
}
