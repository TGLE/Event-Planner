package com.tgle.planner.helpers;

import com.tgle.planner.notification.domain.data.NotificationData;

import java.util.Set;

public record CreatedNotifications(
        Set<Long> recipientIds,
        NotificationData data
) {
}
