package com.tgle.planner.notification.infrastructure.persistence;

import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import com.tgle.planner.notification.infrastructure.persistence.projections.NotificationSummaryView;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface NotificationPersistenceMapper {

    @Mapping(target = "recipient.id", source = "recipientId")
    NotificationEntity toJpaEntity(Notification notification);

    @Mapping(target = "recipientId", source = "recipient.id")
    @Mapping(target = "sentAt", source = "createdAt")
    Notification toDomainEntity(NotificationEntity notificationEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "recipient", ignore = true)
    void updateJpaEntity(Notification notification, @MappingTarget NotificationEntity notificationEntity);

    @Mapping(target = "sentAt", source = "createdAt")
    NotificationSummary toSummary(NotificationSummaryView view);

    List<NotificationEntity> toJpaEntityList(List<Notification> notifications);

    List<Notification> toDomainEntityList(List<NotificationEntity> notificationEntities);
}
