package com.tgle.planner.notification.infrastructure.persistence.repository;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.NotificationRepository;
import com.tgle.planner.notification.domain.enums.NotificationReadFilter;
import com.tgle.planner.notification.infrastructure.persistence.NotificationPersistenceMapper;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import com.tgle.planner.notification.infrastructure.persistence.projections.NotificationSummaryView;
import com.tgle.planner.notification.infrastructure.persistence.specifications.NotificationSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class NotificationRepositoryImpl implements NotificationRepository {

    private final NotificationJpaRepository notificationJpaRepository;
    private final NotificationPersistenceMapper mapper;

    @Override
    public Optional<Notification> findByPublicIdAndRecipientId(Long publicId, Long recipientId) {
        return notificationJpaRepository.findByPublicIdAndRecipientId(publicId, recipientId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public List<NotificationSummary> findAfter(Long recipientId, Long publicId, int limit) {
        Specification<NotificationEntity> specification = NotificationSpecifications.filterAfter(recipientId, publicId);
        return notificationJpaRepository.findBy(specification, query -> query
                        .as(NotificationSummaryView.class)
                        .sortBy(Sort.by(Sort.Direction.ASC, "publicId"))
                        .limit(limit)
                        .all())
                .stream()
                .map(mapper::toSummary)
                .toList();
    }

    @Override
    public Page<NotificationSummary> findNotifications(Long recipientId, NotificationReadFilter filter, Pageable pageable) {
        Specification<NotificationEntity> specification = NotificationSpecifications.filter(recipientId, filter);
        return notificationJpaRepository.findBy(specification, query -> query
                .as(NotificationSummaryView.class)
                .page(pageable))
                .map(mapper::toSummary);
    }

    @Override
    public long countUnread(Long recipientId) {
        return notificationJpaRepository.countByRecipientIdAndReadAtIsNull(recipientId);
    }

    @Override
    public void markAllRead(Long recipientId, Instant now) {
        notificationJpaRepository.markAllRead(recipientId, now);
    }

    @Override
    public int deleteOldNotifications(Instant readNow, Instant undreadNow) {
        return notificationJpaRepository.deleteOldNotifications(readNow, undreadNow);
    }

    @Override
    public Notification save(Notification notification) {
        if (notification.getId() == null) {
            NotificationEntity entity = mapper.toJpaEntity(notification);
            return mapper.toDomainEntity(notificationJpaRepository.save(entity));
        }
        NotificationEntity existingEntity = notificationJpaRepository.findById(notification.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification"));
        mapper.updateJpaEntity(notification, existingEntity);
        return mapper.toDomainEntity(existingEntity);
    }

    @Override
    public List<Notification> saveAll(List<Notification> notifications) {
        Set<Long> existingIds = new HashSet<>();

        for (Notification notification : notifications) {
            if (notification.getId() == null) {
                continue;
            }

            if (!existingIds.add(notification.getId())) {
                throw new IllegalArgumentException("Duplicate notification id found: " + notification.getId());
            }
        }

        if (existingIds.isEmpty()) {
            List<NotificationEntity> entities = mapper.toJpaEntityList(notifications);
            return mapper.toDomainEntityList(notificationJpaRepository.saveAll(entities));
        }

        Map<Long, NotificationEntity> existingEntities = notificationJpaRepository.findAllById(existingIds)
                .stream()
                .collect(Collectors.toMap(NotificationEntity::getId, Function.identity()));

        if (existingEntities.size() < existingIds.size()) {
            Set<Long> missingIds = new HashSet<>(existingIds);
            missingIds.removeAll(existingEntities.keySet());
            throw new ResourceNotFoundException("Notification", "ids", missingIds);
        }

        List<NotificationEntity> entities = new ArrayList<>(notifications.size());
        for (Notification notification : notifications) {
            if (notification.getId() == null) {
                entities.add(mapper.toJpaEntity(notification));
                continue;
            }
            NotificationEntity existing = existingEntities.get(notification.getId());
            mapper.updateJpaEntity(notification, existing);
            entities.add(existing);
        }
        return mapper.toDomainEntityList(notificationJpaRepository.saveAll(entities));
    }
}
