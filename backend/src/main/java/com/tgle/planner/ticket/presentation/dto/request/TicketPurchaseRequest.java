package com.tgle.planner.ticket.presentation.dto.request;

import jakarta.validation.Valid;

public record TicketPurchaseRequest(
        Long ticketTypePublicId,
        @Valid
        PaymentDetailsRequest payment
) {
}
