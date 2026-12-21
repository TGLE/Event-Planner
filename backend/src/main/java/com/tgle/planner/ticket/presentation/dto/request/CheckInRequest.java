package com.tgle.planner.ticket.presentation.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckInRequest(
        @NotBlank
        @Size(max = 100)
        String checkInToken
) {
    @Override
    public String toString() {
        return "CheckInRequest[token=****]";
    }
}
