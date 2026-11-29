package com.tgle.planner.account.presentation.dto.request;

import com.tgle.planner.core.validator.NullOrNotBlank;
import com.tgle.planner.user.enums.ProfileVisibility;
import jakarta.validation.constraints.Size;

public record AccountUpdateRequest(
        @NullOrNotBlank
        @Size(max = 40)
        String firstName,

        @NullOrNotBlank
        @Size(max = 40)
        String lastName,

        ProfileVisibility visibility
) {
}
