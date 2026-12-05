package com.tgle.planner.event.integrationtest;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventState;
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
                    assertThat(response.dates().deletedAt()).isEqualTo(TimeTestConfig.TEST_NOW);
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getState()).isEqualTo(EventState.DELETED);
                    assertThat(event.getDates().getDeletedAt()).isEqualTo(TimeTestConfig.TEST_NOW);
                });
    }

    @Test
    void shouldReturnConflictWhenEventIsAlreadyDeleted() {
        event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

        ErrorTestAssertions.expectConflict(delete(), "The event is already deleted");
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

            EventTestAssertions.expectEventNotFound(delete(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(delete(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            EventTestAssertions.expectEventNotFound(delete(otherAccessToken));
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventForbidden(delete(otherAccessToken));
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserIsJoinedParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        AuthenticatedUser participant = createAuthenticatedUser(2L, "Jane", "Doe");
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));

        EventTestAssertions.expectEventNotFound(delete(participant.accessToken()));
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        EventTestAssertions.expectEventNotFound(delete(accessToken, 999999L));
    }

    private RestTestClient.ResponseSpec delete() {
        return delete(accessToken);
    }

    private RestTestClient.ResponseSpec delete(String accessToken) {
        return delete(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec delete(String accessToken, Long publicId) {
        return restTestClient.delete()
                .uri(eventPath(publicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
