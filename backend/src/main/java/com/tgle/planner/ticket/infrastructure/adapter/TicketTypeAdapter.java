package com.tgle.planner.ticket.infrastructure.adapter;

import com.tgle.planner.event.application.port.TicketTypeChecker;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TicketTypeAdapter implements TicketTypeChecker {

    private final TicketTypeJpaRepository ticketTypeJpaRepository;

    @Override
    public boolean existsForEvent(Long eventId) {
        return ticketTypeJpaRepository.existsByEventId(eventId);
    }
}
