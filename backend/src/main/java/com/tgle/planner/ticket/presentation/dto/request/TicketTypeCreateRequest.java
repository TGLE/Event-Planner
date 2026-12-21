package com.tgle.planner.ticket.presentation.dto.request;

import com.tgle.planner.core.validator.NullOrNotBlank;
import jakarta.validation.constraints.*;

public record TicketTypeCreateRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name cannot exceed maximum length of 100 characters")
        String name,

        @NullOrNotBlank
        @Size(max = 1000, message = "Description cannot exceed maximum length of 1000 characters")
        String description,

        @NotNull
        @PositiveOrZero
        Long price,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a valid ISO 4217 code")
        String currency,

        @Positive(message = "Capacity must be greater than 0")
        Integer capacity
) {
}
