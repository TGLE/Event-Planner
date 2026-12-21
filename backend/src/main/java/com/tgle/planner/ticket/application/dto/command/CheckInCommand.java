package com.tgle.planner.ticket.application.dto.command;

public record CheckInCommand(
        String checkInToken,
        Long eventPublicId,
        Long userId
) {
}
