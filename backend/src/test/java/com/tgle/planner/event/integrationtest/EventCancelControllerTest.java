package com.tgle.planner.event.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.presentation.dto.response.EventResponse;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class EventCancelControllerTest extends BaseEventControllerTest {

    @Test
    void shouldReturnOkWhenEventIsActivePublished() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        cancel()
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.status()).isEqualTo(EventStatus.CANCELLED);
                    assertThat(response.dates().cancelledAt()).isEqualTo(TestClock.DEFAULT_NOW);
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getStatus()).isEqualTo(EventStatus.CANCELLED);
                    assertThat(event.getDates().getCancelledAt()).isEqualTo(TestClock.DEFAULT_NOW);
                });

        assertThat(awaitNotifications()).isEmpty();
    }

    @Nested
    class EventIsInvalidStateTests {

        @Test
        void shouldReturnConflictWhenEventIsAlreadyCancelled() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            ErrorTestAssertions.expectConflict(cancel(), "The event is already cancelled");
        }

        @Test
        void shouldReturnConflictWhenEventIsDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            ErrorTestAssertions.expectConflict(cancel(), "Cannot cancel an event that is deleted");
        }

        @Test
        void shouldReturnConflictWhenEventIsNotPublished() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            ErrorTestAssertions.expectConflict(cancel(), "Only published events can be cancelled");
            assertThat(awaitNotifications()).isEmpty();
        }
    }

    @Nested
    class UserIsNotOrganizerTests {

        @BeforeEach
        void setUpOtherUser() {
            user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            accessToken = accessTokenFor(user);
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            ErrorTestAssertions.expectNotFound(cancel(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            ErrorTestAssertions.expectNotFound(cancel(), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            UserEntity participant = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));

            ErrorTestAssertions.expectNotFound(cancel(), "Event");
            assertThat(awaitNotifications()).isEmpty();
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventForbidden(cancel());
        }

        @Test
        void shouldReturnForbiddenWhenUserIsJoinedParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            EventTestAssertions.expectEventForbidden(cancel());
            assertThat(awaitNotifications()).isEmpty();
        }
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        ErrorTestAssertions.expectNotFound(cancel(999999L), "Event");
    }

    @Test
    void shouldReturnOkWhenOnlyNotifyingJoinedParticipants() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        UserEntity firstRecipient = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        UserEntity secondRecipient = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
        UserEntity removedRecipient = userJpaRepository.save(UserTestFactory.createPrivateUser(4L, "John", "Pork"));

        participantJpaRepository.saveAll(List.of(
                ParticipantTestFactory.createJoined(event, firstRecipient),
                ParticipantTestFactory.createJoined(event, secondRecipient),
                ParticipantTestFactory.createRemoved(event, removedRecipient)
        ));

        cancel().expectStatus().isOk();

        assertEventNotifications(
                NotificationType.EVENT_CANCELLED,
                List.of(firstRecipient, secondRecipient),
                List.of(organizer, removedRecipient)
        );
    }

    private RestTestClient.ResponseSpec cancel() {
        return cancel(event.getPublicId());
    }

    private RestTestClient.ResponseSpec cancel(Long publicId) {
        return restTestClient.post()
                .uri(cancelEventPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String cancelEventPath(Long publicId) {
        return eventPath(publicId) + "/cancel";
    }
}
