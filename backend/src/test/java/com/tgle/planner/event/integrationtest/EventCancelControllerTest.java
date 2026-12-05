package com.tgle.planner.event.integrationtest;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.application.port.ParticipantChecker;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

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
                    assertThat(response.dates().cancelledAt()).isEqualTo(TimeTestConfig.TEST_NOW);
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getStatus()).isEqualTo(EventStatus.CANCELLED);
                    assertThat(event.getDates().getCancelledAt()).isEqualTo(TimeTestConfig.TEST_NOW);
                });
    }

    @Nested
    class WhenEventIsInvalidState {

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

            ErrorTestAssertions.expectConflict(cancel(), "Only published events can be cancelled");
        }
    }

    @Nested
    class WhenUserIsNotOrganizer {
        private String otherAccessToken;

        @BeforeEach
        void setUpOtherUser() {
            otherAccessToken = accessTokenFor(2L);
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            EventTestAssertions.expectEventNotFound(cancel(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(cancel(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            EventTestAssertions.expectEventNotFound(cancel(otherAccessToken));
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventForbidden(cancel(otherAccessToken));
        }
    }

    @Test
    void shouldReturnForbiddenWhenUserIsJoinedParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        AuthenticatedUser participant = createAuthenticatedUser(2L, "Jane", "Doe");
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));

        EventTestAssertions.expectEventForbidden(cancel(participant.accessToken()));
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        EventTestAssertions.expectEventNotFound(cancel(accessToken, 999999L));
    }

    private RestTestClient.ResponseSpec cancel() {
        return cancel(accessToken);
    }

    private RestTestClient.ResponseSpec cancel(String accessToken) {
        return cancel(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec cancel(String accessToken, Long publicId) {
        return restTestClient.post()
                .uri(cancelEventPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String cancelEventPath(Long publicId) {
        return eventPath(publicId) + "/cancel";
    }
}
