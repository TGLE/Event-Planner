package com.tgle.planner.notification;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class NotificationTest {

    private final TestClock testClock = new TestClock();
    private static final Instant SENT_AT = TestClock.DEFAULT_NOW;
    private static final Instant READ_AT = SENT_AT.plus(Duration.ofHours(2));

    @Nested
    class CreateValidationTests {

        private Notification.NotificationBuilder notification;

        @BeforeEach
        void setUp() {
            notification = defaultBuilder();
        }

        @Test
        void shouldFailWhenBlankIsTitle() {
            assertInvalidNotification(notification.title(" "));
        }

        @Test
        void shouldFailWhenTitleExceedMaxLength() {
            String title = "a".repeat(Notification.TITLE_MAX_LENGTH + 1);
            assertInvalidNotification(notification.title(title));
        }

        @Test
        void shouldFailWhenDescriptionExceedMaxLength() {
            String message = "a".repeat(Notification.MESSAGE_MAX_LENGTH + 1);
            assertInvalidNotification(notification.message(message));
        }

        @Test
        void shouldFailWhenResourceTypeIsMissingPublicIdAndViceVersa() {
            assertInvalidNotification(defaultBuilder().resourcePublicId(null));
            assertInvalidNotification(defaultBuilder().resourceType(null));
        }
    }

    @Nested
    class MarkReadTests {

        private Notification unreadNotification;

        @BeforeEach
        void setUp() {
            unreadNotification = defaultBuilder().build();
        }

        @Test
        void shouldSucceedWhenNotificationIsUnread() {
            Notification result = unreadNotification.markRead(READ_AT);

            assertThat(result).isNotSameAs(unreadNotification);
            assertThat(result.getReadAt()).isEqualTo(READ_AT);
            assertThat(result.isRead()).isTrue();
        }

        @Test
        void shouldSucceedIdempotentlyWhenAlreadyRead() {
            Notification alreadyReadNotification = defaultBuilder().readAt(READ_AT).build();
            Instant newReadTime = READ_AT.plusSeconds(30);
            Notification result = alreadyReadNotification.markRead(newReadTime);

            assertThat(result).isSameAs(alreadyReadNotification);
            assertThat(result.getReadAt()).isEqualTo(READ_AT);
        }
    }

    private void assertInvalidNotification(Notification.NotificationBuilder notification) {
        assertThatThrownBy(notification::build).isInstanceOf(IllegalArgumentException.class);
    }

    private Notification.NotificationBuilder defaultBuilder() {
        return Notification.builder()
                .id(1L)
                .publicId(1L)
                .recipientId(1L)
                .title("Test Title")
                .message("Test message")
                .type(NotificationType.EVENT_CANCELLED)
                .resourceType(NotificationResourceType.EVENT)
                .resourcePublicId(1L)
                .readAt(null)
                .sentAt(testClock.instant());
    }
}
