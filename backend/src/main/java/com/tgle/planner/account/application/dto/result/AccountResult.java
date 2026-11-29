package com.tgle.planner.account.application.dto.result;

import com.tgle.planner.user.enums.ProfileVisibility;

public record AccountResult(
        Long publicId,
        String firstName,
        String lastName,
        String email,
        ProfileVisibility visibility
) {
}
