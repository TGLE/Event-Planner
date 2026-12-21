package com.tgle.planner.ticket.presentation.mapper;

import com.tgle.planner.ticket.application.TicketHolder;
import com.tgle.planner.ticket.application.dto.command.CheckInCommand;
import com.tgle.planner.ticket.application.dto.result.CheckInResult;
import com.tgle.planner.ticket.domain.model.Ticket;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.presentation.dto.request.CheckInRequest;
import com.tgle.planner.ticket.presentation.dto.response.CheckInResponse;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CheckInMapper {

    CheckInCommand toCommand(CheckInRequest request, Long eventPublicId, Long userId);
    CheckInResponse toResponse(CheckInResult result);

    @Mapping(target = "firstName", source = "ticketHolder.firstName")
    @Mapping(target = "lastName", source = "ticketHolder.lastName")
    @Mapping(target = "ticketTypeName", source = "ticketType.name")
    CheckInResult toResult(Ticket ticket, TicketHolder ticketHolder, @Nullable TicketType ticketType);
}
