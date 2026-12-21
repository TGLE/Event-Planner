package com.tgle.planner.ticket.application.service;

import com.tgle.planner.event.domain.SnowflakeIdGenerator;
import com.tgle.planner.ticket.domain.data.TicketTypeCreateData;
import com.tgle.planner.ticket.domain.data.TicketTypeUpdateData;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.domain.repository.TicketTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TicketTypeManagementService {

    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final TicketTypeRepository ticketTypeRepository;

    @Transactional
    public TicketType createTicketType(Long eventId, TicketTypeCreateData data) {
        TicketType ticketType = TicketType.create(data, snowflakeIdGenerator.nextId(), eventId);
        return ticketTypeRepository.save(ticketType);
    }

    @Transactional
    public TicketType updateTicketType(TicketType ticketType, TicketTypeUpdateData data,
                                       long soldCount, long issuedCount
    ) {
        ticketType.ensureCanUpdate(data, soldCount, issuedCount);
        return ticketTypeRepository.save(ticketType.update(data));
    }

    @Transactional
    public void deleteTicketType(TicketType ticketType, long issuedCount) {
        ticketType.ensureCanBeDeleted(issuedCount);
        ticketTypeRepository.delete(ticketType);
    }
}
