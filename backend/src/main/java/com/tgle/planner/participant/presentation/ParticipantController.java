package com.tgle.planner.participant.presentation;

import com.tgle.planner.participant.application.dto.result.ParticipantResult;
import com.tgle.planner.participant.application.service.ParticipantService;
import com.tgle.planner.participant.infrastructure.persistence.projections.ParticipantSummary;
import com.tgle.planner.participant.presentation.dto.response.ParticipantResponse;
import com.tgle.planner.participant.presentation.dto.response.ParticipantSummaryResponse;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events/{eventPublicId}/participants")
@RequiredArgsConstructor
public class ParticipantController {

    private final ParticipantService participantService;
    private final ParticipantMapper mapper;

    @PostMapping
    public ResponseEntity<ParticipantResponse> joinEvent(
            @PathVariable Long eventPublicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        ParticipantResult result = participantService.joinEvent(eventPublicId, userPrincipal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(result));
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
        return ResponseEntity.ok(result.map(mapper::toResponse));
    }
}
