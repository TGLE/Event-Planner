package com.tgle.planner.notification.domain.criteria;

import com.tgle.planner.notification.domain.enums.NotificationReadFilter;

public record NotificationFilterCriteria(
        NotificationReadFilter filter
) {
}
