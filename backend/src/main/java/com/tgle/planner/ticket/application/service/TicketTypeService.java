package com.tgle.planner.ticket.application.service;

import com.tgle.planner.event.EventView;
import com.tgle.planner.event.application.service.EventService;
import com.tgle.planner.event.domain.enums.EventRole;
import com.tgle.planner.event.domain.model.Event;
import com.tgle.planner.ticket.application.TicketTypeWithSales;
import com.tgle.planner.ticket.application.dto.command.TicketTypeCreateCommand;
import com.tgle.planner.ticket.application.dto.command.TicketTypeUpdateCommand;
import com.tgle.planner.ticket.application.dto.result.TicketTypeResult;
import com.tgle.planner.ticket.domain.criteria.TicketTypeSearchCriteria;
import com.tgle.planner.ticket.domain.data.TicketTypeCreateData;
import com.tgle.planner.ticket.domain.data.TicketTypeUpdateData;
import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.presentation.mapper.TicketTypeMapper;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TicketTypeService {

    private final EventService eventService;
    private final TicketTypeManagementService ticketTypeManagementService;
    private final TicketTypeLookupService ticketTypeLookupService;
    private final TicketLookupService ticketLookupService;
    private final TicketTypeMapper mapper;

    @Transactional
    public TicketTypeResult createTicketType(TicketTypeCreateCommand command) {
        Event event = eventService.findLockedModifiableEvent(command.eventPublicId(), command.userId());
        event.ensureCanManageTicketTypes();
        TicketTypeCreateData data = mapper.toData(command);
        ticketTypeLookupService.ensureNameNotTaken(event.getId(), data.name());
        TicketType ticketType = ticketTypeManagementService.createTicketType(event.getId(), data);
        return mapper.toResult(new TicketTypeWithSales(ticketType, 0));
    }

    @Transactional
    public TicketTypeResult updateTicketType(TicketTypeUpdateCommand command) {
        Event event = eventService.findLockedModifiableEvent(command.eventPublicId(), command.userId());
        event.ensureCanManageTicketTypes();
        TicketType ticketType = ticketTypeLookupService.findByPublicIdAndEventId(
                command.ticketTypePublicId(), event.getId());
        long soldCount = ticketLookupService.countActiveByTicketTypeId(ticketType.getId());
        long issuedCount = ticketLookupService.countIssuedByTicketTypeId(ticketType.getId());
        TicketTypeUpdateData data = mapper.toData(command);
        ticketTypeLookupService.ensureNameNotTaken(ticketType, data.name());
        TicketType updatedType = ticketTypeManagementService.updateTicketType(ticketType, data, soldCount, issuedCount);
        return mapper.toResult(new TicketTypeWithSales(updatedType, soldCount));
    }

    @Transactional
    public void deleteTicketType(Long eventPublicId, Long ticketTypePublicId, Long userId) {
        Event event = eventService.findLockedModifiableEvent(eventPublicId, userId);
        event.ensureCanManageTicketTypes();
        TicketType ticketType = ticketTypeLookupService.findByPublicIdAndEventId(ticketTypePublicId, event.getId());
        long issuedCount = ticketLookupService.countIssuedByTicketTypeId(ticketType.getId());
        ticketTypeManagementService.deleteTicketType(ticketType, issuedCount);
    }

    @Transactional(readOnly = true)
    public List<TicketTypeResult> getTicketTypes(
            Long eventPublicId, @Nullable Long userId, TicketTypeSearchCriteria criteria
    ) {
        EventView view = eventService.getEvent(eventPublicId, userId);
        if (view.event().isFree()) {
            return List.of();
        }
        TicketTypeSearchCriteria resolvedCriteria = view.role() == EventRole.ORGANIZER
                ? criteria : new TicketTypeSearchCriteria(TicketTypeStatus.ACTIVE);
        List<TicketType> ticketTypes = ticketTypeLookupService.getTicketTypes(view.event().getId(), resolvedCriteria);
        Map<Long, Long> soldTickets = ticketLookupService.countActiveTicketsByType(view.event().getId());

        return ticketTypes.stream()
                .map(type -> new TicketTypeWithSales(type, soldTickets.getOrDefault(type.getId(), 0L)))
                .map(mapper::toResult)
                .toList();
    }
}
