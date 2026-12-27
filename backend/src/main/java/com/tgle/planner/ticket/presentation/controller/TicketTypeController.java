package com.tgle.planner.ticket.presentation.controller;

import com.tgle.planner.ticket.application.dto.command.TicketTypeCreateCommand;
import com.tgle.planner.ticket.application.dto.command.TicketTypeUpdateCommand;
import com.tgle.planner.ticket.application.dto.result.TicketTypeResult;
import com.tgle.planner.ticket.application.service.TicketTypeService;
import com.tgle.planner.ticket.domain.criteria.TicketTypeSearchCriteria;
import com.tgle.planner.ticket.presentation.dto.request.TicketTypeCreateRequest;
import com.tgle.planner.ticket.presentation.dto.request.TicketTypeSearchRequest;
import com.tgle.planner.ticket.presentation.dto.request.TicketTypeUpdateRequest;
import com.tgle.planner.ticket.presentation.dto.response.TicketTypeResponse;
import com.tgle.planner.ticket.presentation.mapper.TicketTypeMapper;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/events/{eventPublicId}/ticket-types")
@RequiredArgsConstructor
public class TicketTypeController {

    private final TicketTypeService ticketTypeService;
    private final TicketTypeMapper mapper;

    @PostMapping
    public ResponseEntity<TicketTypeResponse> createTicketType(
            @PathVariable Long eventPublicId,
            @Valid @RequestBody TicketTypeCreateRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        TicketTypeCreateCommand command = mapper.toCommand(request, eventPublicId, userPrincipal.getId());
        TicketTypeResult result = ticketTypeService.createTicketType(command);
        return ResponseEntity.ok(mapper.toResponse(result));
    }

    @PatchMapping("/{ticketTypePublicId}")
    public ResponseEntity<TicketTypeResponse> updateTicketType(
            @PathVariable Long eventPublicId,
            @PathVariable Long ticketTypePublicId,
            @Valid @RequestBody TicketTypeUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        TicketTypeUpdateCommand command = mapper.toCommand(
                request, eventPublicId, ticketTypePublicId, userPrincipal.getId());
        TicketTypeResult result = ticketTypeService.updateTicketType(command);
        return ResponseEntity.ok(mapper.toResponse(result));
    }

    @GetMapping
    public ResponseEntity<List<TicketTypeResponse>> getTicketTypes(
            @PathVariable Long eventPublicId,
            @Valid TicketTypeSearchRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        Long userId = userPrincipal != null ? userPrincipal.getId() : null;
        TicketTypeSearchCriteria criteria = mapper.toCriteria(request);
        List<TicketTypeResult> result = ticketTypeService.getTicketTypes(eventPublicId, userId, criteria);
        return ResponseEntity.ok(result.stream().map(mapper::toResponse).toList());
    }

    @DeleteMapping("/{ticketTypePublicId}")
    public ResponseEntity<Void> deleteTicketType(
            @PathVariable Long eventPublicId,
            @PathVariable Long ticketTypePublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        ticketTypeService.deleteTicketType(eventPublicId, ticketTypePublicId, userPrincipal.getId());
        return ResponseEntity.noContent().build();
    }
}
