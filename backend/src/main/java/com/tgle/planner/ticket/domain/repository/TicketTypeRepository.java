package com.tgle.planner.ticket.domain.repository;

import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.domain.search.TicketTypeSearchCriteria;

import java.util.List;
import java.util.Optional;

public interface TicketTypeRepository {
    Optional<TicketType> findById(Long id);
    Optional<TicketType> findByPublicIdAndEventId(Long publicId, Long eventId);
    List<TicketType> findAll(Long eventId, TicketTypeSearchCriteria criteria);
    void delete(TicketType ticketType);
    boolean existsByEventIdAndNameIgnoreCase(Long eventId, String name);
    boolean existsByEventIdAndNameIgnoreCaseAndIdNot(Long eventId, String name, Long ticketTypeId);
    TicketType save(TicketType ticketType);
    List<TicketType> saveAll(List<TicketType> ticketTypes);
}
