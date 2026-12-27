package com.tgle.planner.notification.application.listener;

import com.tgle.planner.event.application.event.EventCancelledEvent;
import com.tgle.planner.event.application.event.EventDeletedEvent;
import com.tgle.planner.event.application.event.EventRestoredEvent;
import com.tgle.planner.event.application.event.EventUpdatedEvent;
import com.tgle.planner.event.domain.enums.EventChange;
import com.tgle.planner.notification.application.port.EventInvitationLookup;
import com.tgle.planner.notification.application.port.EventParticipantLookup;
import com.tgle.planner.notification.application.service.NotificationManagementService;
import com.tgle.planner.notification.domain.data.NotificationData;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventNotificationListener {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter
            .ofPattern("d MMM yyyy, HH:mm 'UTC'", Locale.ENGLISH)
            .withZone(ZoneOffset.UTC);

    private final NotificationManagementService notificationManagementService;
    private final EventParticipantLookup eventParticipantLookup;
    private final EventInvitationLookup eventInvitationLookup;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCancelledEvent(EventCancelledEvent event) {
        notifyParticipants(event.eventId(), new NotificationData(
                "Event Cancelled",
                "%s has been cancelled.".formatted(event.title()),
                NotificationType.EVENT_CANCELLED,
                NotificationResourceType.EVENT,
                event.eventPublicId()));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleEventRestored(EventRestoredEvent event) {
        notifyParticipants(event.eventId(), new NotificationData(
                "Event Restored",
                "%s has been restored.".formatted(event.title()),
                NotificationType.EVENT_RESTORED,
                NotificationResourceType.EVENT,
                event.eventPublicId()));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleEventDeleted(EventDeletedEvent event) {
        notifyParticipants(event.eventId(), new NotificationData(
                "Event Deleted",
                "%s has been deleted by the organizer.".formatted(event.title()),
                NotificationType.EVENT_DELETED,
                NotificationResourceType.EVENT,
                event.eventPublicId()));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleEventUpdated(EventUpdatedEvent event) {
        boolean rescheduled = event.changes().contains(EventChange.START_TIME)
                || event.changes().contains(EventChange.END_TIME);
        NotificationData data = rescheduled ? rescheduledData(event) : updatedData(event);

        createFor(event.eventId(), data, () -> {
            Set<Long> recipients = new HashSet<>(eventParticipantLookup.findJoinedUserIds(event.eventId()));
            recipients.addAll(eventInvitationLookup.findPendingInviteeIds(event.eventId()));
            return recipients;
        });
    }

    private NotificationData rescheduledData(EventUpdatedEvent event) {
        String base = "%s has been rescheduled. It now starts %s and ends %s.".formatted(
                event.title(), TIME_FORMAT.format(event.startTime()), TIME_FORMAT.format(event.endTime()));
        String otherChanges = labels(event.changes().stream()
                .filter(change -> change != EventChange.START_TIME && change != EventChange.END_TIME));
        String message = otherChanges.isEmpty() ? base : "%s Also updated %s.".formatted(base, otherChanges);

        return new NotificationData("Event Rescheduled", message, NotificationType.EVENT_RESCHEDULED,
                NotificationResourceType.EVENT, event.eventPublicId());
    }

    private NotificationData updatedData(EventUpdatedEvent event) {
        return new NotificationData(
                "Event Updated",
                "%s has been updated: %s.".formatted(event.title(), labels(event.changes().stream())),
                NotificationType.EVENT_UPDATED,
                NotificationResourceType.EVENT,
                event.eventPublicId());
    }

    private void notifyParticipants(Long eventId, NotificationData data) {
        createFor(eventId, data, () -> eventParticipantLookup.findJoinedUserIds(eventId));
    }

    private void createFor(Long eventId, NotificationData data, Supplier<Set<Long>> recipients) {
        try {
            Set<Long> recipientIds = recipients.get();
            if (recipientIds.isEmpty()) {
                return;
            }
            notificationManagementService.create(recipients.get(), data);
        } catch (RuntimeException e) {
            log.warn("Could not create {} notifications for event {}", data.type(), eventId, e);
        }
    }

    private String labels(Stream<EventChange> changes) {
        return changes.sorted()
                .map(EventNotificationListener::label)
                .collect(Collectors.joining(", "));
    }

    private static String label(EventChange change) {
        return switch (change) {
            case TITLE -> "title";
            case LOCATION -> "location";
            case DESCRIPTION -> "description";
            case START_TIME -> "start time";
            case END_TIME -> "end time";
        };
    }
}
