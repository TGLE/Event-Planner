package com.tgle.planner.notification.domain;

import com.tgle.planner.notification.application.projections.NotificationSummary;
import com.tgle.planner.notification.domain.enums.NotificationReadFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository {
    Optional<Notification> findByPublicIdAndRecipientId(Long publicId, Long recipientId);
    List<NotificationSummary> findAfter(Long recipientId, Long publicId, int limit);
    Page<NotificationSummary> findNotifications(Long recipientId, NotificationReadFilter filter, Pageable pageable);
    long countUnread(Long recipientId);
    void markAllRead(Long recipientId, Instant now);
    int deleteOldNotifications(Instant readNow, Instant undreadNow);
    Notification save(Notification notification);
    List<Notification> saveAll(List<Notification> notifications);
}
