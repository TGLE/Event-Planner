package com.tgle.planner.event.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.presentation.dto.response.EventResponse;
import com.tgle.planner.helpers.AuthenticatedUser;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class EventPublishControllerTest extends BaseEventControllerTest {

    @Test
    void shouldReturnOkWhenDraftIsCompleted() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

        publish()
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.status()).isEqualTo(EventStatus.PUBLISHED);
                    assertThat(response.dates().publishedAt()).isEqualTo(TestClock.DEFAULT_NOW);
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getStatus()).isEqualTo(EventStatus.PUBLISHED);
                    assertThat(event.getDates().getPublishedAt()).isEqualTo(TestClock.DEFAULT_NOW);
                });
    }

    @Test
    void shouldReturnBadRequestWhenRequiredFieldsAreMissing() {
        event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                .location(null)
                .startTime(null)
                .endTime(null)
                .build());

        publish()
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.details())
                            .contains("Location is required")
                            .contains("Start time is required")
                            .contains("End time is required");
                });
    }

    @Nested
    class EventIsInvalidStateTests {

        @Test
        void shouldReturnConflictWhenEventIsAlreadyPublished() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            ErrorTestAssertions.expectConflict(publish(), "The event is already published");
        }

        @Test
        void shouldReturnConflictWhenEventIsDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            ErrorTestAssertions.expectConflict(publish(), "Cannot publish an event that is deleted");
        }

        @Test
        void shouldReturnConflictWhenEventIsNotDraft() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            ErrorTestAssertions.expectConflict(publish(), "Only draft events can be published");
        }
    }

    @Nested
    class UserIsNotOrganizerTests {
        private String otherAccessToken;

        @BeforeEach
        void setUpOtherUser() {
            otherAccessToken = accessTokenFor(2L);
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            ErrorTestAssertions.expectNotFound(publish(otherAccessToken), "Event");
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            ErrorTestAssertions.expectNotFound(publish(otherAccessToken), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            ErrorTestAssertions.expectNotFound(publish(otherAccessToken), "Event");
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventForbidden(publish(otherAccessToken));
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserIsJoinedParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        AuthenticatedUser participant = createAuthenticatedUser(2L, "Jane", "Doe");
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));

        ErrorTestAssertions.expectNotFound(publish(participant.accessToken()), "Event");
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        ErrorTestAssertions.expectNotFound(publish(accessToken, 999999L), "Event");
    }

    private RestTestClient.ResponseSpec publish() {
        return publish(accessToken);
    }

    private RestTestClient.ResponseSpec publish(String accessToken) {
        return publish(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec publish(String accessToken, Long publicId) {
        return restTestClient.post()
                .uri(publishEventPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String publishEventPath(Long publicId) {
        return eventPath(publicId) + "/publish";
    }
}
