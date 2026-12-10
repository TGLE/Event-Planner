package com.tgle.planner.invitation.presentation.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record InviteRequest(
        @NotEmpty
        @Size(max = 50)
        List<@NotNull Long> inviteePublicIds,
        @Size(max = 500)
        String message
) {
}
