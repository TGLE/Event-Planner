package com.tgle.planner.notification.presentation.dto.response;

import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long publicId,
        String title,
        String message,
        NotificationType type,
        NotificationResourceType resourceType,
        Long resourcePublicId,
        Instant readAt,
        Instant sentAt
) {
}
