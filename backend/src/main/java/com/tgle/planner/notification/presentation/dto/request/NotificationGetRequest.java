package com.tgle.planner.notification.presentation.dto.request;

import com.tgle.planner.notification.domain.enums.NotificationReadFilter;

public record NotificationGetRequest(
        NotificationReadFilter filter
) {
}
