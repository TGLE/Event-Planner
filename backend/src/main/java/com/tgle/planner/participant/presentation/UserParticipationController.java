package com.tgle.planner.participant.presentation;

import com.tgle.planner.participant.application.ParticipationSummaryWithBookmark;
import com.tgle.planner.participant.application.projections.ParticipationSummary;
import com.tgle.planner.participant.application.service.ParticipantService;
import com.tgle.planner.participant.domain.criteria.ParticipationSearchCriteria;
import com.tgle.planner.participant.presentation.dto.request.ParticipationSearchRequest;
import com.tgle.planner.participant.presentation.dto.response.ParticipationSummaryResponse;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/participation")
@RequiredArgsConstructor
public class UserParticipationController {

    private final ParticipantService participantService;
    private final ParticipantMapper mapper;

    @GetMapping
    public ResponseEntity<Page<ParticipationSummaryResponse>> getParticipation(
            @Valid ParticipationSearchRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            Pageable pageable
    ) {
        ParticipationSearchCriteria criteria = mapper.toCriteria(request);
        Page<ParticipationSummaryWithBookmark> result = participantService.getParticipation(
                userPrincipal.getId(), criteria, pageable);
        return ResponseEntity.ok(result.map(mapper::toResponse));
    }
}
