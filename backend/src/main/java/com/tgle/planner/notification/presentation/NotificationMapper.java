package com.tgle.planner.notification.presentation;

import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.criteria.NotificationFilterCriteria;
import com.tgle.planner.notification.presentation.dto.request.NotificationGetRequest;
import com.tgle.planner.notification.presentation.dto.response.NotificationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface NotificationMapper {
    NotificationFilterCriteria toCriteria(NotificationGetRequest request);
    NotificationResponse toResponse(Notification notification);
    NotificationResponse toResponse(NotificationSummary summary);
}
