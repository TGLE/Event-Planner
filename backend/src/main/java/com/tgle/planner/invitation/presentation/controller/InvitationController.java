package com.tgle.planner.invitation.presentation.controller;

import com.tgle.planner.invitation.application.dto.command.InviteCommand;
import com.tgle.planner.invitation.application.dto.result.InvitationBatchResult;
import com.tgle.planner.invitation.application.projections.SentInvitationSummary;
import com.tgle.planner.invitation.application.service.InvitationService;
import com.tgle.planner.invitation.domain.criteria.InvitationFilterCriteria;
import com.tgle.planner.invitation.presentation.InvitationMapper;
import com.tgle.planner.invitation.presentation.dto.request.InvitationGetRequest;
import com.tgle.planner.invitation.presentation.dto.request.InviteRequest;
import com.tgle.planner.invitation.presentation.dto.response.InvitationBatchResponse;
import com.tgle.planner.invitation.presentation.dto.response.SentInvitationSummaryResponse;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events/{eventPublicId}/invitations")
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService invitationService;
    private final InvitationMapper mapper;

    @PostMapping
    public ResponseEntity<InvitationBatchResponse> invite(
            @PathVariable Long eventPublicId,
            @Valid @RequestBody InviteRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        InviteCommand command = mapper.toCommand(request, eventPublicId, userPrincipal.getId());
        InvitationBatchResult result = invitationService.invite(command);
        return ResponseEntity.ok(mapper.toResponse(result));
    }

    @GetMapping
    public ResponseEntity<Page<SentInvitationSummaryResponse>> getSentInvitations(
            InvitationGetRequest request,
            @PathVariable Long eventPublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            Pageable pageable
    ) {
        InvitationFilterCriteria criteria = mapper.toCriteria(request);
        Page<SentInvitationSummary> result = invitationService.getSentInvitations(
                eventPublicId, userPrincipal.getId(), criteria, pageable);
        return ResponseEntity.ok(result.map(mapper::toResponse));
    }

    @DeleteMapping("/{userPublicId}")
    public ResponseEntity<Void> revokeInvitation(
            @PathVariable Long eventPublicId,
            @PathVariable Long userPublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        invitationService.revokeInvitation(eventPublicId, userPrincipal.getId(), userPublicId);
        return ResponseEntity.noContent().build();
    }
}
