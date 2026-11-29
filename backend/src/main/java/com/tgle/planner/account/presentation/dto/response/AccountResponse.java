package com.tgle.planner.account.presentation.dto.response;

import com.tgle.planner.user.enums.ProfileVisibility;

public record AccountResponse(
        Long publicId,
        String firstName,
        String lastName,
        String email,
        ProfileVisibility visibility
) {
}
