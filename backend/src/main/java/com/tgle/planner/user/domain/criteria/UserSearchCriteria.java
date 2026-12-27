package com.tgle.planner.user.domain.criteria;

public record UserSearchCriteria(
        String query,
        UserSortOption sortOption
) {
}
