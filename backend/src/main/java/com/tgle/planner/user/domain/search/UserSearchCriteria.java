package com.tgle.planner.user.domain.search;

public record UserSearchCriteria(
        String query,
        UserSortOption sortOption
) {
}
