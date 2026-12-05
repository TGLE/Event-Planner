package com.tgle.planner.user.presentation;

import com.tgle.planner.user.application.service.UserService;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.infrastructure.projections.PublicUserSummary;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import com.tgle.planner.user.presentation.dto.request.UserSearchRequest;
import com.tgle.planner.user.presentation.dto.response.PublicUserResponse;
import com.tgle.planner.user.presentation.dto.response.PublicUserSummaryResponse;
import com.tgle.planner.user.presentation.search.UserSearchCriteria;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserMapper mapper;

    @GetMapping("/{publicId}")
    public ResponseEntity<PublicUserResponse> getProfile(
            @PathVariable Long publicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        Long viewerId = userPrincipal != null ? userPrincipal.getId() : null;
        User user = userService.getPublicProfile(publicId, viewerId);
        return ResponseEntity.ok(mapper.toResponse(user));
    }

    @GetMapping
    public ResponseEntity<Page<PublicUserSummaryResponse>> searchUsers(
            @Valid UserSearchRequest request,
            Pageable pageable
    ) {
        UserSearchCriteria criteria = mapper.toCriteria(request);
        Page<PublicUserSummary> result = userService.searchUsers(criteria, pageable);
        return ResponseEntity.ok(result.map(mapper::toResponse));
    }
}
