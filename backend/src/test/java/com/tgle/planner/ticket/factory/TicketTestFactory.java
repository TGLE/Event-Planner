package com.tgle.planner.ticket.factory;

import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.ticket.domain.enums.TicketStatus;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketEntity;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;

import java.time.Instant;

public final class TicketTestFactory {

    private TicketTestFactory() {}

    public static TicketEntity createActive(
            EventEntity event, UserEntity user, TicketTypeEntity ticketType, String checkInToken
    ) {
        return createActive(event, user, ticketType, checkInToken, null);
    }

    public static TicketEntity createActive(
            EventEntity event, UserEntity user, TicketTypeEntity ticketType, String checkInToken, Instant checkedInAt
    ) {
        return defaultBuilder(event, user, ticketType, checkInToken, checkedInAt)
                .status(TicketStatus.ACTIVE)
                .build();
    }

    public static TicketEntity createVoid(
            EventEntity event, UserEntity user, TicketTypeEntity ticketType, String checkInToken
    ) {
        return createVoid(event, user, ticketType, checkInToken, null);
    }

    public static TicketEntity createVoid(
            EventEntity event, UserEntity user, TicketTypeEntity ticketType, String checkInToken, Instant checkedInAt
    ) {
        return defaultBuilder(event, user, ticketType, checkInToken, checkedInAt)
                .status(TicketStatus.VOID)
                .build();
    }

    public static TicketEntity.TicketEntityBuilder defaultBuilder(
            EventEntity event, UserEntity user, TicketTypeEntity ticketType, String checkInToken
    ) {
        return defaultBuilder(event, user, ticketType, checkInToken, null);
    }

    public static TicketEntity.TicketEntityBuilder defaultBuilder(
            EventEntity event, UserEntity user, TicketTypeEntity ticketType, String checkInToken, Instant checkedInAt
    ) {
        TicketEntity.TicketEntityBuilder builder = TicketEntity.builder()
                .event(event)
                .user(user)
                .checkInToken(checkInToken)
                .checkedInAt(checkedInAt);

        if (event.getEntryType() == EventEntryType.FREE) {
            return builder
                    .ticketType(null)
                    .pricePaid(null)
                    .currency(null)
                    .paymentReference(null);
        }
        return builder
                .ticketType(ticketType)
                .pricePaid(ticketType.getPrice())
                .currency(ticketType.getCurrency())
                .paymentReference(ticketType.getPrice() > 0 ? "TEST-PAYMENT-REFERENCE" : null);
    }
}
