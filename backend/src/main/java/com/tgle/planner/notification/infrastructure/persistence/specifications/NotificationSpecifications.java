package com.tgle.planner.notification.infrastructure.persistence.specifications;

import com.tgle.planner.notification.domain.enums.NotificationReadFilter;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import org.springframework.data.jpa.domain.Specification;

public final class NotificationSpecifications {

    private NotificationSpecifications() {}

    public static Specification<NotificationEntity> filter(Long recipientId, NotificationReadFilter filter) {
        return Specification.where(hasRecipient(recipientId))
                .and(matchesReadFilter(filter));
    }

    public static Specification<NotificationEntity> filterAfter(Long recipientId, Long publicId) {
        return Specification.where(hasRecipient(recipientId))
                .and(publicIdAfter(publicId));
    }

    public static Specification<NotificationEntity> hasRecipient(Long recipientId) {
        return (root, query, cb) -> cb.equal(root.get("recipient").get("id"), recipientId);
    }

    public static Specification<NotificationEntity> publicIdAfter(Long publicId) {
        return (root, query, cb) -> cb.greaterThan(root.get("publicId"), publicId);
    }

    public static Specification<NotificationEntity> matchesReadFilter(NotificationReadFilter filter) {
        return (root, query, cb) -> {
            if (filter == null || filter == NotificationReadFilter.ALL) {
                return null;
            }
            return filter == NotificationReadFilter.UNREAD
                    ? cb.isNull(root.get("readAt"))
                    : cb.isNotNull(root.get("readAt"));
        };
    }
}
