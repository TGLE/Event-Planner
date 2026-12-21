package com.tgle.planner.ticket.presentation.controller;

import com.tgle.planner.ticket.application.dto.result.CheckInResult;
import com.tgle.planner.ticket.application.service.CheckInService;
import com.tgle.planner.ticket.presentation.dto.request.CheckInRequest;
import com.tgle.planner.ticket.presentation.dto.response.CheckInResponse;
import com.tgle.planner.ticket.presentation.mapper.CheckInMapper;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events/{eventPublicId}/check-ins")
@RequiredArgsConstructor
public class CheckInController {

    private final CheckInService checkInService;
    private final CheckInMapper mapper;

    @PostMapping
    public ResponseEntity<CheckInResponse> checkIn(
            @PathVariable Long eventPublicId,
            @Valid @RequestBody CheckInRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        CheckInResult result = checkInService.checkIn(mapper.toCommand(request, eventPublicId, userPrincipal.getId()));
        return ResponseEntity.ok(mapper.toResponse(result));
    }
}
