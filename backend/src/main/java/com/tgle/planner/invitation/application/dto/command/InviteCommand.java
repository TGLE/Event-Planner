package com.tgle.planner.invitation.application.dto.command;

import java.util.List;

public record InviteCommand(
        List<Long> inviteePublicIds,
        String message,
        Long eventPublicId,
        Long userId
) {
}
