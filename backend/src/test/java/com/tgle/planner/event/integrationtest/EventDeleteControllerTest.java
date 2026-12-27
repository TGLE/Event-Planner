package com.tgle.planner.event.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventState;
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

public class EventDeleteControllerTest extends BaseEventControllerTest {

    @Test
    void shouldReturnOkWhenEventIsActive() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

        delete()
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.state()).isEqualTo(EventState.DELETED);
                    assertThat(response.dates().deletedAt()).isEqualTo(TestClock.DEFAULT_NOW);
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getState()).isEqualTo(EventState.DELETED);
                    assertThat(event.getDates().getDeletedAt()).isEqualTo(TestClock.DEFAULT_NOW);
                });

        assertThat(awaitNotifications()).isEmpty();
    }

    @Test
    void shouldReturnConflictWhenEventIsAlreadyDeleted() {
        event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

        ErrorTestAssertions.expectConflict(delete(), "The event is already deleted");
        assertThat(awaitNotifications()).isEmpty();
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

            ErrorTestAssertions.expectNotFound(delete(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            ErrorTestAssertions.expectNotFound(delete(), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            ErrorTestAssertions.expectNotFound(delete(), "Event");
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventForbidden(delete());
        }

        @Test
        void shouldReturnNotFoundWhenUserIsJoinedParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            ErrorTestAssertions.expectNotFound(delete(), "Event");
        }
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        ErrorTestAssertions.expectNotFound(delete(999999L), "Event");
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

        delete().expectStatus().isOk();

        assertEventNotifications(
                NotificationType.EVENT_DELETED,
                List.of(firstRecipient, secondRecipient),
                List.of(organizer, removedRecipient)
        );
    }

    private RestTestClient.ResponseSpec delete() {
        return delete(event.getPublicId());
    }

    private RestTestClient.ResponseSpec delete(Long publicId) {
        return restTestClient.delete()
                .uri(eventPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
