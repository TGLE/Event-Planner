package com.tgle.planner.ticket.presentation.mapper;

import com.tgle.planner.event.application.CapacityMapper;
import com.tgle.planner.ticket.application.TicketTypeWithSales;
import com.tgle.planner.ticket.application.dto.command.TicketTypeCreateCommand;
import com.tgle.planner.ticket.application.dto.command.TicketTypeUpdateCommand;
import com.tgle.planner.ticket.application.dto.result.TicketTypeResult;
import com.tgle.planner.ticket.domain.criteria.TicketTypeSearchCriteria;
import com.tgle.planner.ticket.domain.data.TicketTypeCreateData;
import com.tgle.planner.ticket.domain.data.TicketTypeUpdateData;
import com.tgle.planner.ticket.presentation.dto.request.TicketTypeCreateRequest;
import com.tgle.planner.ticket.presentation.dto.request.TicketTypeSearchRequest;
import com.tgle.planner.ticket.presentation.dto.request.TicketTypeUpdateRequest;
import com.tgle.planner.ticket.presentation.dto.response.TicketTypeResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, uses = CapacityMapper.class)
public interface TicketTypeMapper {
    TicketTypeCreateCommand toCommand(TicketTypeCreateRequest request, Long eventPublicId, Long userId);
    TicketTypeCreateData toData(TicketTypeCreateCommand command);
    TicketTypeUpdateCommand toCommand(TicketTypeUpdateRequest request, Long eventPublicId,
                                      Long ticketTypePublicId, Long userId);
    TicketTypeUpdateData toData(TicketTypeUpdateCommand command);
    TicketTypeSearchCriteria toCriteria(TicketTypeSearchRequest request);

    @Mapping(target = ".", source = "ticketType")
    TicketTypeResult toResult(TicketTypeWithSales ticketTypeWithSales);
    TicketTypeResponse toResponse(TicketTypeResult result);
}
