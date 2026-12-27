package com.tgle.planner.event.integrationtest;

import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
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

public class EventRestoreControllerTest extends BaseEventControllerTest {

    @Test
    void shouldReturnOkForDeletedDraftPrivateEvent() {
        event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

        assertThat(event.getState()).isEqualTo(EventState.DELETED);

        restore()
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(event.getVisibility()).isEqualTo(EventVisibility.PRIVATE);
                    assertThat(event.getStatus()).isEqualTo(EventStatus.DRAFT);
                    assertThat(response.state()).isEqualTo(EventState.ACTIVE);
                    assertThat(response.dates().deletedAt()).isNull();
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getVisibility()).isEqualTo(EventVisibility.PRIVATE);
                    assertThat(event.getStatus()).isEqualTo(EventStatus.DRAFT);
                    assertThat(event.getState()).isEqualTo(EventState.ACTIVE);
                    assertThat(event.getDates()).isNull();
                });

        assertThat(awaitNotifications()).isEmpty();
    }

    @Test
    void shouldReturnOkForDeletedPublishedPublicEvent() {
        event = eventJpaRepository.save(EventTestFactory.createDeletedPublishedPublic(1L, organizer));

        assertThat(event.getState()).isEqualTo(EventState.DELETED);

        restore()
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(event.getVisibility()).isEqualTo(EventVisibility.PUBLIC);
                    assertThat(event.getStatus()).isEqualTo(EventStatus.PUBLISHED);
                    assertThat(response.state()).isEqualTo(EventState.ACTIVE);
                    assertThat(response.dates().deletedAt()).isNull();
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getVisibility()).isEqualTo(EventVisibility.PUBLIC);
                    assertThat(event.getStatus()).isEqualTo(EventStatus.PUBLISHED);
                    assertThat(event.getState()).isEqualTo(EventState.ACTIVE);
                    assertThat(event.getDates().getDeletedAt()).isNull();
                    assertThat(event.getDates().getPublishedAt()).isNotNull();
                });
    }

    @Test
    void shouldReturnConflictWhenEventIsNotDeleted() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

        ErrorTestAssertions.expectConflict(restore(), "Only deleted events can be restored");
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
        void shouldReturnNotFoundForDeletedDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            ErrorTestAssertions.expectNotFound(restore(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeletedDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.defaultPublicBuilder(1L, organizer)
                    .state(EventState.DELETED)
                    .build());

            ErrorTestAssertions.expectNotFound(restore(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeletedPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                    .state(EventState.DELETED)
                    .build());

            ErrorTestAssertions.expectNotFound(restore(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeletedPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .state(EventState.DELETED)
                    .build());

            ErrorTestAssertions.expectNotFound(restore(), "Event");
        }

        @Test
        void shouldReturnNotFoundWhenUserIsJoinedParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            EventTestAssertions.expectEventForbidden(restore());
            assertThat(awaitNotifications()).isEmpty();
        }
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        ErrorTestAssertions.expectNotFound(restore(999999L), "Event");
    }

    @Test
    void shouldReturnOkWhenOnlyNotifyingJoinedParticipants() {
        event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

        UserEntity firstRecipient = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        UserEntity secondRecipient = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
        UserEntity removedRecipient = userJpaRepository.save(UserTestFactory.createPrivateUser(4L, "John", "Pork"));

        participantJpaRepository.saveAll(List.of(
                ParticipantTestFactory.createJoined(event, firstRecipient),
                ParticipantTestFactory.createJoined(event, secondRecipient),
                ParticipantTestFactory.createRemoved(event, removedRecipient)
        ));

        restore().expectStatus().isOk();

        assertEventNotifications(
                NotificationType.EVENT_RESTORED,
                List.of(firstRecipient, secondRecipient),
                List.of(organizer, removedRecipient)
        );
    }

    private RestTestClient.ResponseSpec restore() {
        return restore(event.getPublicId());
    }

    private RestTestClient.ResponseSpec restore(Long publicId) {
        return restTestClient.post()
                .uri(restoreEventPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String restoreEventPath(Long publicId) {
        return eventPath(publicId) + "/restore";
    }
}
