package com.tgle.planner.notification.presentation;

import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.application.service.NotificationService;
import com.tgle.planner.notification.domain.criteria.NotificationFilterCriteria;
import com.tgle.planner.notification.presentation.dto.request.NotificationGetRequest;
import com.tgle.planner.notification.presentation.dto.response.NotificationResponse;
import com.tgle.planner.notification.presentation.dto.response.UnreadCountResponse;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationMapper mapper;

    @PatchMapping("/{publicId}/read")
    public ResponseEntity<Void> markRead(
            @PathVariable Long publicId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        notificationService.markRead(publicId, userPrincipal.getId());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllRead(
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        notificationService.markAllRead(userPrincipal.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> getNotifications(
            NotificationGetRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            Pageable pageable
    ) {
        NotificationFilterCriteria criteria = mapper.toCriteria(request);
        Page<NotificationSummary> result = notificationService.getNotifications(
                userPrincipal.getId(), criteria, pageable);
        return ResponseEntity.ok(result.map(mapper::toResponse));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> getUnreadCount(
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        long count = notificationService.getUnreadCount(userPrincipal.getId());
        return ResponseEntity.ok(new UnreadCountResponse(count));
    }
}
