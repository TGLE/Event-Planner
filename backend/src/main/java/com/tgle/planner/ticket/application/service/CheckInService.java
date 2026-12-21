package com.tgle.planner.ticket.application.service;

import com.tgle.planner.core.properties.CheckInProperties;
import com.tgle.planner.event.application.service.EventService;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.ticket.application.TicketHolder;
import com.tgle.planner.ticket.application.dto.command.CheckInCommand;
import com.tgle.planner.ticket.application.dto.result.CheckInResult;
import com.tgle.planner.ticket.application.port.TicketHolderLookup;
import com.tgle.planner.ticket.domain.model.Ticket;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.presentation.mapper.CheckInMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CheckInService {

    private final EventService eventService;
    private final TicketLookupService ticketLookupService;
    private final TicketTypeLookupService ticketTypeLookupService;
    private final TicketManagementService ticketManagementService;
    private final TicketHolderLookup ticketHolderLookup;
    private final CheckInProperties properties;
    private final Clock clock;
    private final CheckInMapper mapper;

    @Transactional
    public CheckInResult checkIn(CheckInCommand command) {
        Event event = eventService.findModifiableEvent(command.eventPublicId(), command.userId());
        Instant now = Instant.now(clock);
        event.ensureCheckInOpen(now, properties.lead());
        Ticket ticket = ticketLookupService.findByEventIdAndCheckInToken(event.getId(), command.checkInToken());
        Ticket checkIn = ticketManagementService.checkIn(ticket, now);
        TicketType ticketType = checkIn.getTicketTypeId() == null
                ? null
                : ticketTypeLookupService.findById(checkIn.getTicketTypeId());
        TicketHolder ticketHolder = ticketHolderLookup.findById(checkIn.getUserId());
        return mapper.toResult(checkIn, ticketHolder, ticketType);
    }
}
