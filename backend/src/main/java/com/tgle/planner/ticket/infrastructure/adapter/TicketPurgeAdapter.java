package com.tgle.planner.ticket.infrastructure.adapter;

import com.tgle.planner.event.application.port.EventDataPurger;
import com.tgle.planner.event.application.port.PaidTicketChecker;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketJpaRepository;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TicketPurgeAdapter implements EventDataPurger, PaidTicketChecker {

    private final TicketJpaRepository ticketJpaRepository;
    private final TicketTypeJpaRepository ticketTypeJpaRepository;

    @Override
    public boolean existsPaidForEvent(Long eventId) {
        return ticketJpaRepository.existsByEventIdAndPaymentReferenceIsNotNull(eventId);
    }

    @Override
    public void purgeByEventId(Long eventId) {
        ticketJpaRepository.deleteByEventId(eventId);
        ticketTypeJpaRepository.deleteByEventId(eventId);
    }
}
