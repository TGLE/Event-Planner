package com.tgle.planner.ticket.application.service;

import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.ticket.application.dto.result.TicketResult;
import com.tgle.planner.ticket.domain.TicketPurchase;
import com.tgle.planner.ticket.domain.model.Ticket;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.presentation.mapper.TicketMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketManagementService ticketManagementService;
    private final TicketLookupService ticketLookupService;
    private final TicketTypeLookupService ticketTypeLookupService;
    private final TicketMapper mapper;

    @Transactional
    public void issueTicket(Event event, Long userId, TicketPurchase purchase) {
        if (event.isFree()) {
            purchase.ensureValidForFreeEvent();
            ticketManagementService.issueFreeTicket(event.getId(), userId);
            return;
        }
        purchase.ensureValidForTicketedEvent();
        TicketType type = ticketTypeLookupService.findByPublicIdAndEventId(purchase.ticketTypePublicId(), event.getId());
        long soldCount = ticketLookupService.countActiveByTicketTypeId(type.getId());
        ticketManagementService.issuePaidTicket(event.getId(), userId, type, soldCount, purchase.payment());
    }

    @Transactional
    public void voidTicketOnLeave(Long eventId, Long userId) {
        Ticket ticket = ticketLookupService.findActiveByEventIdAndUserId(eventId, userId);
        ticket.ensureCanLeave();
        ticketManagementService.voidTicket(ticket);
    }

    @Transactional
    public void voidTicket(Long eventId, Long userId) {
        Ticket ticket = ticketLookupService.findActiveByEventIdAndUserId(eventId, userId);
        ticketManagementService.voidTicket(ticket);
    }

    @Transactional(readOnly = true)
    public TicketResult getActiveTicket(Long eventId, Long userId) {
        Ticket ticket = ticketLookupService.getActiveByEventIdAndUserId(eventId, userId);
        TicketType ticketType = ticket.getTicketTypeId() == null
                ? null
                : ticketTypeLookupService.findById(ticket.getTicketTypeId());
        return mapper.toResult(ticket, ticketType);
    }
}
