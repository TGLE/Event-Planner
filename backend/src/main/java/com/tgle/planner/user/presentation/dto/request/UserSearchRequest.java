package com.tgle.planner.user.presentation.dto.request;

import com.tgle.planner.user.presentation.search.UserSortOption;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserSearchRequest(
        @NotBlank
        @Size(min = 2, max = 100)
        String query,
        UserSortOption sortOption
) {
}
