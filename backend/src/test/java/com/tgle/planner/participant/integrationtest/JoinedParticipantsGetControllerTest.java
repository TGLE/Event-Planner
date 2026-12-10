package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.participant.baseintegration.BaseParticipantControllerTest;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.participant.presentation.dto.response.ParticipantSummaryResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.util.JsonPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class JoinedParticipantsGetControllerTest extends BaseParticipantControllerTest {

    @Autowired
    private TimeTestConfig.TestClock testClock;

    private UserEntity participant;

    @BeforeEach
    void setUpParticipant() {
        participant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                3L, "John", "Smith"));
    }

    @Test
    void shouldReturnResultWhenFindingOnlyJoinedParticipantsAsOrganizer() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        UserEntity secondParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                4L, "John", "Snow"));
        UserEntity thirdParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                5L, "John", "Adams"));

        participantJpaRepository.saveAll(List.of(
                ParticipantTestFactory.createJoined(event, participant),
                ParticipantTestFactory.createJoined(event, secondParticipant),
                ParticipantTestFactory.createRemoved(event, thirdParticipant)
        ));

        accessToken = accessTokenFor(organizer);

        getParticipants()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipantSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(ParticipantSummaryResponse::userPublicId)
                            .containsExactlyInAnyOrder(3L, 4L);
                });
    }

    @Test
    void shouldReturnResultWhenFindingOnlyJoinedParticipantsAsEventParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        participantJpaRepository.saveAll(List.of(
                ParticipantTestFactory.createJoined(event, participant),
                ParticipantTestFactory.createJoined(event, user)
        ));

        getParticipants()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipantSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getContent())
                            .extracting(ParticipantSummaryResponse::userPublicId)
                            .containsExactlyInAnyOrder(1L, 3L);
                });
    }

    @Test
    void shouldReturnEmptyResultWhenFindingNoParticipantAsOrganizer() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        accessToken = accessTokenFor(organizer);

        getParticipants(accessToken)
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipantSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getTotalElements()).isZero();
                });
    }

    @Test
    void shouldReturnResultWhenPaginatedAndOldestFirst() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        UserEntity secondParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                4L, "John", "Snow"));
        UserEntity thirdParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                5L, "John", "Adams"));

        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
        testClock.advance(Duration.ofDays(1));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, secondParticipant));
        testClock.advance(Duration.ofDays(1));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, thirdParticipant));
        testClock.reset();

        accessToken = accessTokenFor(organizer);

        restTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(participantPath(event.getPublicId()))
                        .queryParam("size", 2)
                        .build())
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<ParticipantSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getTotalElements()).isEqualTo(3);
                    assertThat(response.getContent())
                            .extracting(ParticipantSummaryResponse::userPublicId)
                            .containsExactly(3L, 4L);
                });
    }

    @Nested
    class WhenUserIsNonParticipant {

        @Test
        void shouldReturnForbiddenForPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, participant)
            ));

            expectParticipantsNotViewable(getParticipants());
        }

        @Test
        void shouldReturnForbiddenForPublishedPublicEventAsRemovedParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, participant),
                    ParticipantTestFactory.createRemoved(event, user)
            ));

            expectParticipantsNotViewable(getParticipants());
        }

        @Test
        void shouldReturnNotFoundForDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, participant)
            ));

            EventTestAssertions.expectEventNotFound(getParticipants());
        }

        @Test
        void shouldReturnNotFoundForDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, participant)
            ));

            EventTestAssertions.expectEventNotFound(getParticipants());
        }

        @Test
        void shouldReturnNotFoundForPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, participant)
            ));

            EventTestAssertions.expectEventNotFound(getParticipants());
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            EventTestAssertions.expectEventNotFound(getParticipants(accessToken, 999999L));
        }
    }

    private void expectParticipantsNotViewable(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectForbidden(responseSpec,
                "Only the organizer and participants can view participants");
    }

    private RestTestClient.ResponseSpec getParticipants() {
        return getParticipants(accessToken);
    }

    private RestTestClient.ResponseSpec getParticipants(String accessToken) {
        return getParticipants(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec getParticipants(String accessToken, Long eventPublicId) {
        return restTestClient.get()
                .uri(participantPath(eventPublicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
