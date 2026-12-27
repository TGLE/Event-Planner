package com.tgle.planner.ticket.application.service;

import com.tgle.planner.core.errorhandling.exception.ResourceAlreadyExistsException;
import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.ticket.domain.criteria.TicketTypeSearchCriteria;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.domain.repository.TicketTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketTypeLookupService {

    private final TicketTypeRepository ticketTypeRepository;

    @Transactional(readOnly = true)
    public TicketType findById(Long id) {
        return ticketTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket type"));
    }

    @Transactional(readOnly = true)
    public TicketType findByPublicIdAndEventId(Long publicId, Long eventId) {
        return ticketTypeRepository.findByPublicIdAndEventId(publicId, eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket type"));
    }

    @Transactional(readOnly = true)
    public List<TicketType> getTicketTypes(Long eventId, TicketTypeSearchCriteria criteria) {
        return ticketTypeRepository.findAll(eventId, criteria);
    }

    @Transactional(readOnly = true)
    public void ensureNameNotTaken(Long eventId, String name) {
        if (name == null || name.isBlank()) {
            return;
        }
        String trimmedName = name.trim();
        if (ticketTypeRepository.existsByEventIdAndNameIgnoreCase(eventId, trimmedName)) {
            throw new ResourceAlreadyExistsException("Ticket type", "name", trimmedName);
        }
    }

    @Transactional(readOnly = true)
    public void ensureNameNotTaken(TicketType ticketType, String name) {
        if (name == null || name.isBlank()) {
            return;
        }
        String trimmedName = name.trim();
        if (ticketType.getName().equalsIgnoreCase(trimmedName)) {
            return;
        }
        if (ticketTypeRepository.existsByEventIdAndNameIgnoreCaseAndIdNot(
                ticketType.getEventId(), trimmedName, ticketType.getId())) {
            throw new ResourceAlreadyExistsException("Ticket type", "name", trimmedName);
        }
    }
}
