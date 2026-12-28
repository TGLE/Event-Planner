package com.tgle.planner.ticket;

import com.tgle.planner.helpers.CreatedNotifications;
import com.tgle.planner.notification.application.listener.TicketNotificationListener;
import com.tgle.planner.notification.application.service.NotificationManagementService;
import com.tgle.planner.notification.domain.Notification;
import com.tgle.planner.notification.domain.data.NotificationData;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.ticket.application.event.TicketPurchasedEvent;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

public class TicketNotificationListenerTest {

    private static final long ORGANIZER_ID = 1L;
    private static final long BUYER_ID = 2L;

    private final List<CreatedNotifications> createdNotifications = new ArrayList<>();
    private final Set<Long> failingRecipientIds = new HashSet<>();

    private final NotificationManagementService notificationManagementService =
            new NotificationManagementService(null, null, null, null) {
                public List<Notification> create(Collection<Long> recipientIds, NotificationData data) {
                    if (!Collections.disjoint(recipientIds, failingRecipientIds)) {
                        throw new RuntimeException("Failed to save notifications");
                    }
                    createdNotifications.add(new CreatedNotifications(Set.copyOf(recipientIds), data));
                    return List.of();
                }
            };

    private final TicketNotificationListener listener = new TicketNotificationListener(notificationManagementService);

    @Test
    void shouldSucceedNotifyingOrganizerWhenBuyerNotificationFails() {
        failingRecipientIds.add(BUYER_ID);
        TicketPurchasedEvent event = new TicketPurchasedEvent(1L, "Party Meetup", "VIP", BUYER_ID, ORGANIZER_ID);

        assertThatCode(() -> listener.handleTicketPurchased(event)).doesNotThrowAnyException();

        assertThat(createdNotifications)
                .singleElement()
                .satisfies(notification -> {
                    assertThat(notification.recipientIds()).containsExactly(ORGANIZER_ID);
                    assertThat(notification.data().type()).isEqualTo(NotificationType.TICKET_PURCHASED);
                    assertThat(notification.data().resourceType()).isEqualTo(NotificationResourceType.EVENT);
                    assertThat(notification.data().resourcePublicId()).isEqualTo(1L);
                    assertThat(notification.data().message()).contains("VIP").contains("Party Meetup");
                });
    }
}
