package com.tgle.planner.ticket.factory;

import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;

public final class TicketTypeTestFactory {

    private TicketTypeTestFactory() {}

    public static TicketTypeEntity createArchived(Long publicId, EventEntity event) {
        return archivedBuilder(publicId, event).build();
    }

    public static TicketTypeEntity createDefault(Long publicId, EventEntity event) {
        return defaultBuilder(publicId, event).build();
    }

    public static TicketTypeEntity.TicketTypeEntityBuilder archivedBuilder(Long publicId, EventEntity event) {
        return defaultBuilder(publicId, event)
                .status(TicketTypeStatus.ARCHIVED);
    }

    public static TicketTypeEntity.TicketTypeEntityBuilder defaultBuilder(Long publicId, EventEntity event) {
        return TicketTypeEntity.builder()
                .publicId(publicId)
                .event(event)
                .name("Test ticket")
                .description("This is a test ticket")
                .price(100L)
                .currency("USD")
                .status(TicketTypeStatus.ACTIVE);
    }
}
