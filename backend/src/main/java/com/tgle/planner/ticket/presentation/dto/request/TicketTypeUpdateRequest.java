package com.tgle.planner.ticket.presentation.dto.request;

import com.tgle.planner.core.validator.NullOrNotBlank;
import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.openapitools.jackson.nullable.JsonNullable;

public record TicketTypeUpdateRequest(
        @NullOrNotBlank
        @Size(max = 100, message = "Name cannot exceed maximum length of 100 characters")
        String name,

        @NullOrNotBlank
        @Size(max = 1000, message = "Description cannot exceed maximum length of 1000 characters")
        JsonNullable<String> description,

        @PositiveOrZero
        Long price,

        @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a valid ISO 4217 code")
        String currency,

        @Positive(message = "Capacity must be greater than 0")
        JsonNullable<Integer> capacity,

        TicketTypeStatus status
) {
}
