package com.tgle.planner.ticket.application.dto.command;

public record TicketTypeCreateCommand(
        Long eventPublicId,
        Long userId,
        String name,
        String description,
        Long price,
        String currency,
        Integer capacity
) {
}
