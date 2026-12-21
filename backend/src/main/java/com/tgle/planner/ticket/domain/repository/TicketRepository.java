package com.tgle.planner.ticket.domain.repository;

import com.tgle.planner.ticket.domain.enums.TicketStatus;
import com.tgle.planner.ticket.domain.model.Ticket;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface TicketRepository {

    long countByTicketTypeId(Long ticketTypeId);
    long countByTicketTypeIdAndStatus(Long ticketTypeId, TicketStatus status);
    Optional<Ticket> findByEventIdAndUserIdAndStatus(Long eventId, Long userId, TicketStatus status);
    Optional<Ticket> findByEventIdAndCheckInToken(Long eventId, String checkInToken);
    Map<Long, Long> countTicketsByType(Long eventId, TicketStatus status);
    Ticket save(Ticket ticket);
    List<Ticket> saveAll(List<Ticket> tickets);
}
