package com.tgle.planner.user.presentation.search;

public record UserSearchCriteria(
        String query,
        UserSortOption sortOption
) {
}
