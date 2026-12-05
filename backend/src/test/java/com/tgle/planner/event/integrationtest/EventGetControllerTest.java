package com.tgle.planner.event.integrationtest;

import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.presentation.dto.response.EventResponse;
import com.tgle.planner.event.presentation.dto.response.PublicEventResponse;
import com.tgle.planner.helpers.AuthenticatedUser;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class EventGetControllerTest extends BaseEventControllerTest {

    @Nested
    class WhenUserIsOrganizer {

        @Test
        void shouldReturnOkForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            getEvent(accessToken)
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(event.getPublicId());
                        assertThat(response.visibility()).isEqualTo(EventVisibility.PRIVATE);
                        assertThat(response.status()).isEqualTo(EventStatus.DRAFT);
                        assertThat(response.state()).isEqualTo(EventState.ACTIVE);
                        assertThat(response.dates()).isNotNull();
                        assertThat(response.dates().publishedAt()).isNull();
                    });
        }

        @Test
        void shouldReturnOkForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            getEvent(accessToken)
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(event.getPublicId());
                        assertThat(response.visibility()).isEqualTo(EventVisibility.PUBLIC);
                        assertThat(response.status()).isEqualTo(EventStatus.DRAFT);
                        assertThat(response.state()).isEqualTo(EventState.ACTIVE);
                        assertThat(response.dates()).isNotNull();
                        assertThat(response.dates().publishedAt()).isNull();
                    });
        }

        @Test
        void shouldReturnOkForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            getEvent(accessToken)
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(event.getPublicId());
                        assertThat(response.visibility()).isEqualTo(EventVisibility.PRIVATE);
                        assertThat(response.status()).isEqualTo(EventStatus.PUBLISHED);
                        assertThat(response.state()).isEqualTo(EventState.ACTIVE);
                        assertThat(response.dates().publishedAt()).isNotNull();
                    });
        }

        @Test
        void shouldReturnOkForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            getEvent(accessToken)
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(event.getPublicId());
                        assertThat(response.visibility()).isEqualTo(EventVisibility.PUBLIC);
                        assertThat(response.status()).isEqualTo(EventStatus.PUBLISHED);
                        assertThat(response.state()).isEqualTo(EventState.ACTIVE);
                        assertThat(response.dates().publishedAt()).isNotNull();
                    });
        }
    }

    @Nested
    class WhenUserIsAnonymous {

        @Test
        void shouldReturnOkForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            getEvent()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.publicId").exists()
                    .jsonPath("$.visibility").doesNotExist()
                    .jsonPath("$.status").isEqualTo(EventStatus.PUBLISHED.toString())
                    .jsonPath("$.state").doesNotExist()
                    .jsonPath("$.dates.publishedAt").exists();
        }

        @Test
        void shouldReturnOkForCancelledPublic() {
            event = eventJpaRepository.save(EventTestFactory.createCancelledPublic(1L, organizer));

            getEvent()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.publicId").exists()
                    .jsonPath("$.visibility").doesNotExist()
                    .jsonPath("$.status").isEqualTo(EventStatus.CANCELLED.toString())
                    .jsonPath("$.state").doesNotExist()
                    .jsonPath("$.dates.publishedAt").exists()
                    .jsonPath("$.dates.cancelledAt").exists();
        }

        @Test
        void shouldReturnOkForFinishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createFinishedPublic(1L, organizer));

            getEvent()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.publicId").exists()
                    .jsonPath("$.visibility").doesNotExist()
                    .jsonPath("$.status").isEqualTo(EventStatus.FINISHED.toString())
                    .jsonPath("$.state").doesNotExist()
                    .jsonPath("$.dates.publishedAt").exists()
                    .jsonPath("$.dates.finishedAt").exists();
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent());
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent());
        }

        @Test
        void shouldReturnNotFoundForCancelledPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent());
        }

        @Test
        void shouldReturnNotFoundForFinishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent());
        }

        @Test
        void shouldReturnNotFoundForDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent());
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
        void shouldReturnOkForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            getEvent(otherAccessToken)
                    .expectStatus().isOk();
        }

        @Test
        void shouldReturnOkForCancelledPublic() {
            event = eventJpaRepository.save(EventTestFactory.createCancelledPublic(1L, organizer));

            getEvent(otherAccessToken)
                    .expectStatus().isOk();
        }

        @Test
        void shouldReturnOkForFinishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createFinishedPublic(1L, organizer));

            getEvent(otherAccessToken)
                    .expectStatus().isOk();
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForCancelledPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForFinishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent(otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            EventTestAssertions.expectEventNotFound(getEvent(otherAccessToken));
        }
    }

    @Nested
    class WhenUserIsParticipant {
        private AuthenticatedUser participant;

        @BeforeEach
        void setUpParticipant() {
            participant = createAuthenticatedUser(2L, "Jane", "Doe");
        }

        @Test
        void shouldReturnOkForPublishedPrivateWhenJoined() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));

            getEvent(participant.accessToken())
                    .expectStatus().isOk();
        }

        @Test
        void shouldReturnOkForCancelledPrivateWhenJoined() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));

            getEvent(participant.accessToken())
                    .expectStatus().isOk();
        }

        @Test
        void shouldReturnNotFoundForDraftPrivateWhenJoined() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));

            EventTestAssertions.expectEventNotFound(getEvent(participant.accessToken()));
        }

        @Test
        void shouldReturnNotFoundForDeletedPrivateWhenJoined() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));

            EventTestAssertions.expectEventNotFound(getEvent(participant.accessToken()));
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivateWhenRemoved() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, participant.user()));

            EventTestAssertions.expectEventNotFound(getEvent(participant.accessToken()));
        }
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        EventTestAssertions.expectEventNotFound(getEvent(accessToken, 999999L));
    }

    private RestTestClient.ResponseSpec getEvent() {
        return getEvent(null);
    }

    private RestTestClient.ResponseSpec getEvent(String accessToken) {
        return getEvent(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec getEvent(String accessToken, Long publicId) {
        return restTestClient.get()
                .uri(eventPath(publicId))
                .headers(httpHeaders -> {
                    if (accessToken != null) {
                        httpHeaders.setBearerAuth(accessToken);
                    }
                })
                .exchange();
    }
}
