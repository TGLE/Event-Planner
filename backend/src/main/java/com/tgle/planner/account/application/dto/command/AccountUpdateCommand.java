package com.tgle.planner.account.application.dto.command;

import com.tgle.planner.user.enums.ProfileVisibility;

public record AccountUpdateCommand(
        String firstName,
        String lastName,
        ProfileVisibility visibility,
        Long userId
) {
}
