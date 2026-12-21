package com.tgle.planner.ticket.application.service;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.ticket.domain.enums.TicketStatus;
import com.tgle.planner.ticket.domain.model.Ticket;
import com.tgle.planner.ticket.domain.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class TicketLookupService {

    private final TicketRepository ticketRepository;

    @Transactional(readOnly = true)
    public Ticket findActiveByEventIdAndUserId(Long eventId, Long userId) {
        return ticketRepository.findByEventIdAndUserIdAndStatus(eventId, userId, TicketStatus.ACTIVE)
                .orElseThrow(() -> new IllegalStateException("Joined participant has no active tickets"));
    }

    @Transactional(readOnly = true)
    public Ticket getActiveByEventIdAndUserId(Long eventId, Long userId) {
        return ticketRepository.findByEventIdAndUserIdAndStatus(eventId, userId, TicketStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket"));
    }

    @Transactional(readOnly = true)
    public Ticket findByEventIdAndCheckInToken(Long eventId, String checkInToken) {
        return ticketRepository.findByEventIdAndCheckInToken(eventId, checkInToken)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket"));
    }

    @Transactional(readOnly = true)
    public long countActiveByTicketTypeId(Long ticketTypeId) {
        return ticketRepository.countByTicketTypeIdAndStatus(ticketTypeId, TicketStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public long countIssuedByTicketTypeId(Long ticketTypeId) {
        return ticketRepository.countByTicketTypeId(ticketTypeId);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> countActiveTicketsByType(Long eventId) {
        return ticketRepository.countTicketsByType(eventId, TicketStatus.ACTIVE);
    }
}
