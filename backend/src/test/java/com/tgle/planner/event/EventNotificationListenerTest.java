package com.tgle.planner.event;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.application.event.EventCancelledEvent;
import com.tgle.planner.event.application.event.EventUpdatedEvent;
import com.tgle.planner.event.domain.enums.EventChange;
import com.tgle.planner.helpers.CreatedNotifications;
import com.tgle.planner.notification.application.listener.EventNotificationListener;
import com.tgle.planner.notification.application.port.EventInvitationLookup;
import com.tgle.planner.notification.application.port.EventParticipantLookup;
import com.tgle.planner.notification.application.service.NotificationManagementService;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.data.NotificationData;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

public class EventNotificationListenerTest {

    private static final TestClock testClock = new TestClock();
    private static final EventCancelledEvent CANCELLED_EVENT = new EventCancelledEvent(1L, 1L, "Party Meetup");
    private final List<CreatedNotifications> createdNotifications = new ArrayList<>();

    private final NotificationManagementService notificationManagementService =
            new NotificationManagementService(null, null, null, null) {

                @Override
                public List<Notification> create(Collection<Long> recipientIds, NotificationData data) {
                    createdNotifications.add(new CreatedNotifications(Set.copyOf(recipientIds), data));
                    return List.of();
                }
            };

    @Test
    void shouldSucceedAtSwallowingAndLoggingWhenRecipientLookupFailsOnCancelled() {
        EventParticipantLookup lookup = _ -> {
            throw new RuntimeException("Database not found");
        };
        EventNotificationListener listener = new EventNotificationListener(
                notificationManagementService, lookup, _ -> Set.of()
        );

        assertThatCode(() -> listener.handleCancelledEvent(CANCELLED_EVENT)).doesNotThrowAnyException();

        assertThat(createdNotifications).isEmpty();
    }

    @Test
    void shouldSucceedAtNotCallingCreateWhenNoParticipantsExist() {
        EventParticipantLookup lookup = _ -> Set.of();
        EventNotificationListener listener = new EventNotificationListener(
                notificationManagementService, lookup, _ -> Set.of()
        );

        listener.handleCancelledEvent(CANCELLED_EVENT);

        assertThat(createdNotifications).isEmpty();
    }

    @Test
    void shouldSucceedSwallowingAndLoggingWhenRecipientLookupFailsOnUpdate() {
        EventParticipantLookup participantLookup = _ -> {
            throw new RuntimeException("Database unavailable");
        };
        EventInvitationLookup invitationLookup = _ -> Set.of(5L);
        EventNotificationListener listener = new EventNotificationListener(
                notificationManagementService, participantLookup, invitationLookup
        );
        EventUpdatedEvent event = new EventUpdatedEvent(1L, 1L, "Party Meetup",
                testClock.instant().plus(Duration.ofHours(1)),
                testClock.instant().plus(Duration.ofHours(2)),
                Set.of(EventChange.TITLE)
        );

        assertThatCode(() -> listener.handleEventUpdated(event)).doesNotThrowAnyException();
    }

    @Test
    void shouldSucceedFormattingChangesInDeclarationOrder() {
        EventParticipantLookup participantLookup = _ -> Set.of(5L);
        EventInvitationLookup invitationLookup = _ -> Set.of();
        EventNotificationListener listener = new EventNotificationListener(
                notificationManagementService, participantLookup, invitationLookup
        );
        Set<EventChange> unorderedChanges = new LinkedHashSet<>(List.of(
                EventChange.TITLE, EventChange.LOCATION, EventChange.DESCRIPTION));

        EventUpdatedEvent event = new EventUpdatedEvent(1L, 1L, "Party Meetup",
                testClock.instant().plus(Duration.ofHours(1)),
                testClock.instant().plus(Duration.ofHours(2)),
                unorderedChanges
        );

        listener.handleEventUpdated(event);

        assertThat(createdNotifications)
                .singleElement()
                .satisfies(notification -> {
                    assertThat(notification.recipientIds()).containsExactly(5L);
                    assertThat(notification.data().type()).isEqualTo(NotificationType.EVENT_UPDATED);
                    assertThat(notification.data().resourceType()).isEqualTo(NotificationResourceType.EVENT);
                    assertThat(notification.data().resourcePublicId()).isEqualTo(1L);
                    assertThat(notification.data().message()).endsWith(": title, location, description.");
                });
    }
}
