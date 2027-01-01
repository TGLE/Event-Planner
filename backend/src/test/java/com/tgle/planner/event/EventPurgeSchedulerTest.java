package com.tgle.planner.event;

import com.tgle.planner.BaseSchedulerIntegrationTest;
import com.tgle.planner.bookmark.factory.BookmarkTestFactory;
import com.tgle.planner.bookmark.infrastructure.persistence.repository.BookmarkJpaRepository;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.EventPurgeScheduler;
import com.tgle.planner.event.infrastructure.persistence.entity.EventDatesEmbeddable;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.notification.factory.NotificationTestFactory;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.participant.infrastructure.persistence.entity.ParticipantEntity;
import com.tgle.planner.participant.infrastructure.persistence.repository.ParticipantJpaRepository;
import com.tgle.planner.ticket.factory.TicketTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketEntity;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketJpaRepository;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class EventPurgeSchedulerTest extends BaseSchedulerIntegrationTest {

    @Autowired
    private EventPurgeScheduler eventPurgeScheduler;

    @Autowired
    private ParticipantJpaRepository participantJpaRepository;

    @Autowired
    private BookmarkJpaRepository bookmarkJpaRepository;

    @Autowired
    private TicketJpaRepository ticketJpaRepository;

    @Autowired
    private TicketTypeJpaRepository ticketTypeJpaRepository;

    private final Instant cutoff = now.minus(Duration.ofDays(30));

    private UserEntity attendee;
    private EventEntity event;
    private TicketTypeEntity ticketType;

    @BeforeEach
    void setUp() {
        organizer = userJpaRepository.save(UserTestFactory.createPrivateUser(1L, "John", "Doe"));
    }

    @Test
    void shouldSucceedPurgingDeletedEventsAndKeepingNotifications() throws IOException {
        attendee = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        UserEntity invitee = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Snow"));

        String imagePath = "events/10/background.jpg";
        Path storedImage = tempDir().resolve(imagePath);
        Files.createDirectories(storedImage.getParent());
        Files.writeString(storedImage, "image-bytes");

        event = createDeletedEvent(1L, cutoff, imagePath, EventEntryType.TICKET_REQUIRED);

        ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event).price(0L).build());

        ticketJpaRepository.save(TicketTestFactory.createActive(event, attendee, ticketType, "token_1"));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, attendee));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, invitee));
        bookmarkJpaRepository.save(BookmarkTestFactory.createDefault(event, attendee));

        NotificationEntity notification = notificationJpaRepository.save(NotificationTestFactory
                .defaultBuilder(1L, attendee)
                .type(NotificationType.EVENT_DELETED).build());

        eventPurgeScheduler.purgeDeletedEvents();

        assertThat(eventJpaRepository.findAll()).isEmpty();
        assertThat(ticketJpaRepository.findAll()).isEmpty();
        assertThat(ticketTypeJpaRepository.findAll()).isEmpty();
        assertThat(participantJpaRepository.findAll()).isEmpty();
        assertThat(invitationJpaRepository.findAll()).isEmpty();
        assertThat(bookmarkJpaRepository.findAll()).isEmpty();
        assertThat(Files.exists(storedImage)).isFalse();

        assertThat(notificationJpaRepository.findAll())
                .extracting(NotificationEntity::getId)
                .containsExactly(notification.getId());
    }

    @Test
    void shouldSucceedSkippingEventsWithPaidTickets() {
        attendee = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));

        event = createDeletedEvent(1L, cutoff.minus(Duration.ofDays(1)), null, EventEntryType.TICKET_REQUIRED);

        ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
        TicketEntity ticket = ticketJpaRepository.save(TicketTestFactory.createActive(
                event, attendee, ticketType, "token_1"));
        ParticipantEntity participant = participantJpaRepository.save(ParticipantTestFactory.createJoined(
                event, attendee));

        eventPurgeScheduler.purgeDeletedEvents();

        assertThat(eventJpaRepository.findAll())
                .extracting(EventEntity::getId)
                .containsExactly(event.getId());
        assertThat(ticketJpaRepository.findAll())
                .extracting(TicketEntity::getId)
                .containsExactly(ticket.getId());
        assertThat(ticketTypeJpaRepository.findAll())
                .extracting(TicketTypeEntity::getId)
                .containsExactly(ticketType.getId());
        assertThat(participantJpaRepository.findAll())
                .extracting(ParticipantEntity::getId)
                .containsExactly(participant.getId());
    }

    @Test
    void shouldSucceedSkippingActiveOrRecentEvents() {
        EventEntity deletedEvent = createDeletedEvent(1L, cutoff.plusSeconds(1), null, null);
        EventEntity activeEvent = eventJpaRepository.save(EventTestFactory.createPublishedPublic(2L, organizer));

        eventPurgeScheduler.purgeDeletedEvents();

        assertThat(eventJpaRepository.findAll())
                .extracting(EventEntity::getId)
                .containsExactlyInAnyOrder(deletedEvent.getId(), activeEvent.getId());
    }

    private EventEntity createDeletedEvent(
            Long publicId, Instant deletedAt, String imagePath, EventEntryType entryType
    ) {
        var builder = EventTestFactory.deletedPublishedPublicBuilder(publicId, organizer)
                .dates(EventDatesEmbeddable.builder()
                        .publishedAt(cutoff.minus(Duration.ofDays(5)))
                        .deletedAt(deletedAt)
                        .build());

        if (imagePath != null) {
            builder.imagePath(imagePath);
        }
        if (entryType != null) {
            builder.entryType(entryType);
        }
        return eventJpaRepository.save(builder.build());
    }
}
