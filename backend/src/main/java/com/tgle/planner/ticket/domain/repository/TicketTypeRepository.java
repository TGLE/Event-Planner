package com.tgle.planner.ticket.domain.repository;

import com.tgle.planner.ticket.domain.model.TicketType;

import java.util.List;

public interface TicketTypeRepository {
    TicketType save(TicketType ticketType);
    List<TicketType> saveAll(List<TicketType> ticketTypes);
}
