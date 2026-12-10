package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.participant.baseintegration.BaseParticipantControllerTest;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.participant.presentation.dto.response.ParticipantResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

public class ParticipantJoinControllerTest extends BaseParticipantControllerTest {

    @ParameterizedTest
    @EnumSource(EventEntryType.class)
    void shouldReturnCreatedWhenJoiningPublishedPublicEvent(EventEntryType entryType) {
        event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                .entryType(entryType)
                .build());

        joinEvent()
                .expectStatus().isCreated()
                .expectBody(ParticipantResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.eventPublicId()).isEqualTo(1L);
                    assertThat(response.status()).isEqualTo(ParticipantStatus.JOINED);
                });

        assertParticipantStatus(event, user, ParticipantStatus.JOINED);
    }

    @Nested
    class WhenUserCannotJoin {

        @BeforeEach
        void setUpPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        }

        @Test
        void shouldReturnConflictWhenParticipantAlreadyJoined() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            ErrorTestAssertions.expectConflict(joinEvent(), "You have already joined this event");

            assertOnlyParticipant(event, user, ParticipantStatus.JOINED);
        }

        @Test
        void shouldReturnConflictWhenOrganizerJoinsOwnEvent() {
            accessToken = accessTokenFor(organizer);

            ErrorTestAssertions.expectConflict(joinEvent(),
                    "The organizer cannot create their own event"
            );

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnForbiddenWhenJoiningAsRemovedParticipant() {
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));

            ErrorTestAssertions.expectForbidden(joinEvent(), "You can no longer join this event");

            assertOnlyParticipant(event, user, ParticipantStatus.REMOVED);
        }
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnNotFoundWhenJoiningDraftPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(joinEvent());

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnNotFoundWhenJoiningDeletedPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeletedPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(joinEvent());

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnNotFoundWhenJoiningPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            EventTestAssertions.expectEventNotFound(joinEvent());

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            EventTestAssertions.expectEventNotFound(joinEvent(accessToken, 999999L));

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnConflictWhenJoiningCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.createCancelledPublic(1L, organizer));

            ErrorTestAssertions.expectConflict(joinEvent(), "Only published events can be joined");

            assertNoParticipantCreated();
        }
    }

    @Nested
    class WhenEventHasCapacityLimit {

        @BeforeEach
        void setUpCapacityEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .capacity(1)
                    .build());
        }

        @Test
        void shouldReturnCreatedWhenJoiningEventWithOneSpotLeft() {
            joinEvent()
                    .expectStatus().isCreated()
                    .expectBody(ParticipantResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.status()).isEqualTo(ParticipantStatus.JOINED);
                    });

            assertParticipantStatus(event, user, ParticipantStatus.JOINED);
        }

        @Test
        void shouldReturnConflictWhenJoiningFullEvent() {
            UserEntity joinedUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, joinedUser));

            ErrorTestAssertions.expectConflict(joinEvent(), "The event is full");

            assertThat(participantJpaRepository.findAll())
                    .hasSize(1);
        }

        @Test
        void shouldReturnCreatedWhenJoiningEventWithRemovedParticipant() {
            UserEntity joinedUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, joinedUser));

            joinEvent()
                    .expectStatus().isCreated()
                    .expectBody(ParticipantResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.status()).isEqualTo(ParticipantStatus.JOINED);
                    });

            assertThat(participantJpaRepository.findAll())
                    .satisfiesExactlyInAnyOrder(
                            participant -> {
                                assertThat(participant.getUser().getId()).isEqualTo(joinedUser.getId());
                                assertThat(participant.getEvent().getId()).isEqualTo(event.getId());
                                assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.REMOVED);
                            },
                            participant -> {
                                assertThat(participant.getUser().getId()).isEqualTo(user.getId());
                                assertThat(participant.getEvent().getId()).isEqualTo(event.getId());
                                assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.JOINED);
                            });
        }

        @Test
        void shouldReturnConflictWhenParticipantAlreadyJoinedFullEvent() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            ErrorTestAssertions.expectConflict(joinEvent(), "You have already joined this event");

            assertOnlyParticipant(event, user, ParticipantStatus.JOINED);
        }

        @Test
        void shouldReturnCreatedAndConflictWhenJoiningConcurrently() {
            UserEntity secondUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            String otherAccessToken = accessTokenFor(secondUser);
            CountDownLatch start = new CountDownLatch(1);

            try (var executor = Executors.newFixedThreadPool(2)) {
                var firstRequest = CompletableFuture.supplyAsync(() -> joinEvent(accessToken, start), executor);
                var secondRequest = CompletableFuture.supplyAsync(() -> joinEvent(otherAccessToken, start), executor);

                start.countDown();

                HttpStatusCode firstStatus = firstRequest.join();
                HttpStatusCode secondStatus = secondRequest.join();

                assertThat(List.of(firstStatus, secondStatus))
                        .containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);

                UserEntity joinedParticipant = (firstStatus == HttpStatus.CREATED) ? user : secondUser;

                assertOnlyParticipant(event, joinedParticipant, ParticipantStatus.JOINED);
            }
        }
    }

    private HttpStatusCode joinEvent(String accessToken, CountDownLatch start) {
        try {
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out for start latch");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        return joinEvent(accessToken)
                .returnResult(Void.class)
                .getStatus();
    }

    private RestTestClient.ResponseSpec joinEvent() {
        return joinEvent(accessToken);
    }

    private RestTestClient.ResponseSpec joinEvent(String accessToken) {
        return joinEvent(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec joinEvent(String accessToken, Long eventPublicId) {
        return restTestClient.post()
                .uri(participantPath(eventPublicId))
                .headers(headers -> headers.setBearerAuth(accessToken))
                .exchange();
    }
}
