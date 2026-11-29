package com.tgle.planner.user.domain.data;

import com.tgle.planner.user.enums.ProfileVisibility;

public record UserUpdateData(
        String firstName,
        String lastName,
        ProfileVisibility visibility
) {
}
