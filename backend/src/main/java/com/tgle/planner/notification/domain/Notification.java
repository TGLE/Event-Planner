package com.tgle.planner.notification.domain;

import com.tgle.planner.notification.domain.data.NotificationData;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.Objects;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Notification {

    public static final int TITLE_MAX_LENGTH = 100;
    public static final int MESSAGE_MAX_LENGTH = 500;

    @EqualsAndHashCode.Include
    private final Long id;
    private final Long publicId;
    private final Long recipientId;
    private final String title;
    private final String message;
    private final NotificationType type;
    private final NotificationResourceType resourceType;
    private final Long resourcePublicId;
    private final Instant readAt;
    private final Instant sentAt;

    @Builder(toBuilder = true)
    private Notification(Long id, Long publicId, Long recipientId, String title, String message, NotificationType type,
                         @Nullable NotificationResourceType resourceType, @Nullable Long resourcePublicId,
                         Instant readAt, Instant sentAt
    ) {
        if ((resourceType == null) != (resourcePublicId == null)) {
            throw new IllegalArgumentException("Resource type and resource public ID must be set together");
        }
        this.id = id;
        this.publicId = Objects.requireNonNull(publicId, "Public ID must not be null");
        this.recipientId = Objects.requireNonNull(recipientId, "Recipient ID must not be null");
        this.title = requireText(title, TITLE_MAX_LENGTH, "Title");
        this.message = requireText(message, MESSAGE_MAX_LENGTH, "Message");
        this.type = Objects.requireNonNull(type, "Notification type must not be null");
        this.resourceType = resourceType;
        this.resourcePublicId = resourcePublicId;
        this.readAt = readAt;
        this.sentAt = sentAt;
    }

    public static Notification create(NotificationData data, Long publicId, Long recipientId) {
        return Notification.builder()
                .publicId(publicId)
                .recipientId(recipientId)
                .title(data.title())
                .message(data.message())
                .type(data.type())
                .resourceType(data.resourceType())
                .resourcePublicId(data.resourcePublicId())
                .build();
    }

    public Notification markRead(Instant now) {
        if (isRead()) {
            return this;
        }
        return toBuilder()
                .readAt(now)
                .build();
    }

    public boolean isRead() {
        return readAt != null;
    }

    private static String requireText(String value, int maxLength, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(field + " must not exceed " + maxLength + " characters");
        }
        return value;
    }
}
