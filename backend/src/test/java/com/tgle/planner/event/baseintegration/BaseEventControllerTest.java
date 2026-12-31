package com.tgle.planner.event.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.BaseControllerTest;
import com.tgle.planner.bookmark.infrastructure.persistence.repository.BookmarkJpaRepository;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.infrastructure.persistence.repository.EventJpaRepository;
import com.tgle.planner.notification.domain.enums.NotificationResourceType;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import com.tgle.planner.participant.infrastructure.persistence.repository.ParticipantJpaRepository;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketEntity;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketJpaRepository;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public abstract class BaseEventControllerTest extends BaseControllerTest {

    protected static final String EVENT_PATH = ApiPaths.EVENTS;

    @Autowired
    protected EventJpaRepository eventJpaRepository;

    @Autowired
    protected BookmarkJpaRepository bookmarkJpaRepository;

    @Autowired
    protected ParticipantJpaRepository participantJpaRepository;

    @Autowired
    protected TicketTypeJpaRepository ticketTypeJpaRepository;

    @Autowired
    protected TicketJpaRepository ticketJpaRepository;

    protected EventEntity event;
    protected UserEntity organizer;
    protected TicketTypeEntity ticketType;
    protected TicketEntity ticket;

    @BeforeEach
    protected void setUp() {
        organizer = signIn(1L, "John", "Doe");
    }

    protected List<NotificationEntity> awaitNotifications() {
        awaitAsyncIdle();
        awaitAsyncIdle();
        return notificationJpaRepository.findAll();
    }

    protected void assertEventNotifications(
            NotificationType expectedType,
            List<UserEntity> expectedRecipients,
            List<UserEntity> excludedUsers
    ) {
        assertEventNotifications(expectedType, expectedRecipients, excludedUsers, event.getTitle());
    }

    protected void assertEventNotifications(
            NotificationType expectedType,
            List<UserEntity> expectedRecipients,
            List<UserEntity> excludedUsers,
            String title
    ) {
        assertThat(awaitNotifications())
                .hasSize(expectedRecipients.size())
                .allSatisfy(saved -> {
                    assertThat(saved.getType()).isEqualTo(expectedType);
                    assertThat(saved.getResourceType()).isEqualTo(NotificationResourceType.EVENT);
                    assertThat(saved.getResourcePublicId()).isEqualTo(event.getPublicId());
                    assertThat(saved.getMessage()).contains(title);
                })
                .extracting(saved -> saved.getRecipient().getId())
                .containsExactlyInAnyOrderElementsOf(expectedRecipients.stream().map(UserEntity::getId).toList())
                .doesNotContainAnyElementsOf(excludedUsers.stream().map(UserEntity::getId).toList());
    }

    protected void assertInvitationNotification(UserEntity expectedRecipient, NotificationType expectedType) {
        assertThat(awaitNotifications())
                .singleElement()
                .satisfies(saved -> {
                    assertThat(saved.getRecipient().getId()).isEqualTo(expectedRecipient.getId());
                    assertThat(saved.getType()).isEqualTo(expectedType);
                    assertThat(saved.getResourceType()).isEqualTo(NotificationResourceType.EVENT);
                    assertThat(saved.getResourcePublicId()).isEqualTo(event.getPublicId());
                    assertThat(saved.getMessage()).contains(event.getTitle());
                });
    }

    protected void assertTicketPurchaseNotification(TicketTypeEntity ticketType) {
        assertThat(awaitNotifications())
                .satisfiesExactlyInAnyOrder(
                        saved -> {
                            assertThat(saved.getRecipient().getId()).isEqualTo(user.getId());
                            assertThat(saved.getType()).isEqualTo(NotificationType.TICKET_PURCHASED);
                            assertThat(saved.getResourceType()).isEqualTo(NotificationResourceType.EVENT);
                            assertThat(saved.getResourcePublicId()).isEqualTo(event.getPublicId());
                            assertThat(saved.getMessage()).contains(ticketType.getName()).contains(event.getTitle());
                        },
                        saved -> {
                            assertThat(saved.getRecipient().getId()).isEqualTo(organizer.getId());
                            assertThat(saved.getType()).isEqualTo(NotificationType.TICKET_PURCHASED);
                            assertThat(saved.getResourceType()).isEqualTo(NotificationResourceType.EVENT);
                            assertThat(saved.getResourcePublicId()).isEqualTo(event.getPublicId());
                            assertThat(saved.getMessage()).contains(ticketType.getName()).contains(event.getTitle());
                        }
                );
    }

    protected String eventPath(Long publicId) {
        return EVENT_PATH + "/" + publicId;
    }
}
