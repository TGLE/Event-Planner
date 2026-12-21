package com.tgle.planner.participant.presentation;

import com.tgle.planner.participant.application.dto.result.ParticipantResult;
import com.tgle.planner.participant.application.projections.ParticipantSummary;
import com.tgle.planner.participant.application.service.ParticipantService;
import com.tgle.planner.participant.presentation.dto.response.ParticipantResponse;
import com.tgle.planner.participant.presentation.dto.response.ParticipantSummaryResponse;
import com.tgle.planner.ticket.application.dto.result.TicketResult;
import com.tgle.planner.ticket.domain.TicketPurchase;
import com.tgle.planner.ticket.presentation.dto.request.TicketPurchaseRequest;
import com.tgle.planner.ticket.presentation.dto.response.TicketResponse;
import com.tgle.planner.ticket.presentation.mapper.TicketMapper;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events/{eventPublicId}/participants")
@RequiredArgsConstructor
public class ParticipantController {

    private final ParticipantService participantService;
    private final ParticipantMapper participantMapper;
    private final TicketMapper ticketMapper;

    @PostMapping
    public ResponseEntity<ParticipantResponse> joinEvent(
            @PathVariable Long eventPublicId,
            @Valid @RequestBody(required = false) TicketPurchaseRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        TicketPurchase purchase = ticketMapper.toTicketPurchase(request);
        ParticipantResult result = participantService.joinEvent(eventPublicId, userPrincipal.getId(), purchase);
        return ResponseEntity.status(HttpStatus.CREATED).body(participantMapper.toResponse(result));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> leaveEvent(
            @PathVariable Long eventPublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        participantService.leaveEvent(eventPublicId, userPrincipal.getId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{userPublicId}")
    public ResponseEntity<Void> removeParticipant(
            @PathVariable Long eventPublicId,
            @PathVariable Long userPublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        participantService.removeParticipant(eventPublicId, userPrincipal.getId(), userPublicId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<Page<ParticipantSummaryResponse>> getParticipants(
            @PathVariable Long eventPublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            Pageable pageable
    ) {
        Page<ParticipantSummary> result = participantService.getParticipants(
                eventPublicId, userPrincipal.getId(), pageable);
        return ResponseEntity.ok(result.map(participantMapper::toResponse));
    }

    @GetMapping("/me/ticket")
    public ResponseEntity<TicketResponse> getParticipantTicket(
            @PathVariable Long eventPublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        TicketResult result = participantService.getParticipantTicket(eventPublicId, userPrincipal.getId());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ticketMapper.toResponse(result));
    }
}
