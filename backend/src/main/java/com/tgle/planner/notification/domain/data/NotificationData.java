package com.tgle.planner.notification.domain.data;

import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import org.jspecify.annotations.Nullable;

public record NotificationData(
        String title,
        String message,
        NotificationType type,
        @Nullable NotificationResourceType resourceType,
        @Nullable Long resourcePublicId
) {
}
