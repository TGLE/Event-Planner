package com.tgle.planner.invitation.presentation.controller;

import com.tgle.planner.invitation.application.dto.result.InvitationResult;
import com.tgle.planner.invitation.application.projections.ReceivedInvitationSummary;
import com.tgle.planner.invitation.application.service.InvitationService;
import com.tgle.planner.invitation.domain.criteria.InvitationFilterCriteria;
import com.tgle.planner.invitation.presentation.InvitationMapper;
import com.tgle.planner.invitation.presentation.dto.request.InvitationGetRequest;
import com.tgle.planner.invitation.presentation.dto.response.InvitationResponse;
import com.tgle.planner.invitation.presentation.dto.response.ReceivedInvitationSummaryResponse;
import com.tgle.planner.ticket.domain.TicketPurchase;
import com.tgle.planner.ticket.presentation.dto.request.TicketPurchaseRequest;
import com.tgle.planner.ticket.presentation.mapper.TicketMapper;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/invitations")
@RequiredArgsConstructor
public class UserInvitationController {

    private final InvitationService invitationService;
    private final InvitationMapper invitationMapper;
    private final TicketMapper ticketMapper;

    @PostMapping("/{eventPublicId}/accept")
    public ResponseEntity<InvitationResponse> accept(
            @PathVariable Long eventPublicId,
            @Valid @RequestBody(required = false) TicketPurchaseRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        TicketPurchase purchase = ticketMapper.toTicketPurchase(request);
        InvitationResult result = invitationService.acceptInvitation(eventPublicId, userPrincipal.getId(), purchase);
        return ResponseEntity.ok(invitationMapper.toResponse(result));
    }

    @PostMapping("{eventPublicId}/decline")
    public ResponseEntity<InvitationResponse> decline(
            @PathVariable Long eventPublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        InvitationResult result = invitationService.declineInvitation(eventPublicId, userPrincipal.getId());
        return ResponseEntity.ok(invitationMapper.toResponse(result));
    }

    @GetMapping
    public ResponseEntity<Page<ReceivedInvitationSummaryResponse>> getReceivedInvitations(
            InvitationGetRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            Pageable pageable
    ) {
        InvitationFilterCriteria criteria = invitationMapper.toCriteria(request);
        Page<ReceivedInvitationSummary> result = invitationService.getReceivedInvitations(
                userPrincipal.getId(), criteria, pageable);
        return ResponseEntity.ok(result.map(invitationMapper::toResponse));
    }
}
