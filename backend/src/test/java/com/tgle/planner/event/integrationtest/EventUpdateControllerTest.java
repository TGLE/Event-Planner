package com.tgle.planner.event.integrationtest;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.presentation.dto.request.EventUpdateRequest;
import com.tgle.planner.event.presentation.dto.response.EventResponse;
import com.tgle.planner.helpers.AuthenticatedUser;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.openapitools.jackson.nullable.JsonNullable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class EventUpdateControllerTest extends BaseEventControllerTest {

    @Test
    void shouldReturnOkWhenRequestIsValid() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

        var request = new EventUpdateRequest(
                "Updated Event",
                JsonNullable.of("Updated location"),
                JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined(),
                JsonNullable.of(100),
                JsonNullable.undefined(),
                JsonNullable.of(EventEntryType.TICKET_REQUIRED)
        );

        update(request)
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.publicId()).isEqualTo(1L);
                    assertThat(response.title()).isEqualTo("Updated Event");
                    assertThat(response.location()).isEqualTo("Updated location");
                    assertThat(response.description()).isEqualTo("This is a test event");
                    assertThat(response.startTime()).isEqualTo("2026-08-01T01:00:00Z");
                    assertThat(response.endTime()).isEqualTo("2026-08-01T02:00:00Z");
                    assertThat(response.capacity()).isEqualTo(100);
                    assertThat(response.visibility()).isEqualTo(EventVisibility.PRIVATE);
                    assertThat(response.entryType()).isEqualTo(EventEntryType.TICKET_REQUIRED);
                    assertThat(response.status()).isEqualTo(EventStatus.DRAFT);
                    assertThat(response.state()).isEqualTo(EventState.ACTIVE);
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> {
                    assertThat(event.getTitle()).isEqualTo("Updated Event");
                    assertThat(event.getLocation()).isEqualTo("Updated location");
                    assertThat(event.getCapacity()).isEqualTo(100);
                    assertThat(event.getEntryType()).isEqualTo(EventEntryType.TICKET_REQUIRED);
                    assertThat(event.getOrganizer().getId()).isEqualTo(organizer.getId());
                });
    }

    @Test
    void shouldReturnOkForDraftWhenTitleIsNull() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        var request = new EventUpdateRequest(
                null, JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined(),
                JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined()
        );

        update(request)
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.title()).isEqualTo("Test Event");
                });

        assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                .hasValueSatisfying(event -> assertThat(event.getTitle()).isEqualTo("Test Event"));
    }

    @Nested
    class WhenUpdatingEventTimes {

        @Test
        void shouldReturnBadRequestForDraftWhenTimeRangeIsInvalid() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            var request = new EventUpdateRequest(
                    null,
                    JsonNullable.undefined(), JsonNullable.undefined(),
                    JsonNullable.of(TimeTestConfig.TEST_NOW.plus(Duration.ofHours(2))),
                    JsonNullable.of(TimeTestConfig.TEST_NOW.plus(Duration.ofHours(1))),
                    JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined()
            );

            update(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsEntry("updateTimeRange", "Invalid time range");
                    });
        }

        @Test
        void shouldReturnBadRequestForDraftWhenStartTimeIsInPast() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            EventUpdateRequest request = new EventUpdateRequest(
                    null,
                    JsonNullable.undefined(), JsonNullable.undefined(),
                    JsonNullable.of(TimeTestConfig.TEST_NOW.minus(Duration.ofHours(1))),
                    JsonNullable.of(TimeTestConfig.TEST_NOW.plus(Duration.ofHours(1))),
                    JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined()
            );

            update(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).contains("Start time must be in the future");
                    });
        }
    }

    @Test
    void shouldReturnBadRequestForPublishedWhenRequestIsInvalid() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

        var request = new EventUpdateRequest(
                null,
                JsonNullable.of(null),
                JsonNullable.undefined(),
                JsonNullable.of(TimeTestConfig.TEST_NOW.plus(Duration.ofHours(2))),
                JsonNullable.of(TimeTestConfig.TEST_NOW.plus(Duration.ofHours(3))),
                JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined()
        );

        update(request)
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.details())
                            .contains("Location cannot be cleared for a published event")
                            .contains("Cannot change start time on a published event")
                            .contains("Cannot change end time on a published event");
                });
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnConflictWhenEventIsDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            var request = createEventUpdateRequestTitleOnly();

            ErrorTestAssertions.expectConflict(update(request), "Cannot update an event that is deleted");
        }

        @Test
        void shouldReturnConflictWhenEventIsFinished() {
            event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));
            var request = createEventUpdateRequestTitleOnly();

            ErrorTestAssertions.expectConflict(update(request), "Cannot update an event that is finished");
        }
    }

    @Nested
    class WhenEventIsCancelled {

        @BeforeEach
        void setUpCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
        }

        @Test
        void shouldReturnOkWhenOnlyDescriptionIsProvided() {
            var request = new EventUpdateRequest(
                    null,
                    JsonNullable.undefined(),
                    JsonNullable.of("Updated description"),
                    JsonNullable.undefined(), JsonNullable.undefined(),
                    JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined()
            );

            update(request)
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.description()).isEqualTo("Updated description");
                    });

            assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                    .hasValueSatisfying(event -> {
                        assertThat(event.getDescription()).isEqualTo("Updated description");
                    });
        }

        @Test
        void shouldReturnConflictWhenOnlyTitleIsProvided() {
            var request = createEventUpdateRequestTitleOnly();

            ErrorTestAssertions.expectConflict(update(request), "Only the description can be changed");
        }

        @Test
        void shouldReturnConflictWhenTitleAndDescriptionAreProvided() {
            var request = new EventUpdateRequest(
                    "Updated Event",
                    JsonNullable.undefined(),
                    JsonNullable.of("Update description"),
                    JsonNullable.undefined(), JsonNullable.undefined(),
                    JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined()
            );

            ErrorTestAssertions.expectConflict(update(request), "Only the description can be changed");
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
            var request = createEventUpdateRequestTitleOnly();

            EventTestAssertions.expectEventNotFound(update(request, otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));
            var request = createEventUpdateRequestTitleOnly();

            EventTestAssertions.expectEventNotFound(update(request, otherAccessToken));
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            var request = createEventUpdateRequestTitleOnly();

            EventTestAssertions.expectEventNotFound(update(request, otherAccessToken));
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            var request = createEventUpdateRequestTitleOnly();

            EventTestAssertions.expectEventForbidden(update(request, otherAccessToken));
        }
    }

    @Nested
    class WhenUpdatingParticipantCapacity {
        private UserEntity firstParticipant;
        private UserEntity secondParticipant;

        @BeforeEach
        void setUpParticipants() {
            firstParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                    2L, "John", "Smith")
            );
            secondParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                    3L, "Jane", "Doe")
            );
        }

        @Test
        void shouldReturnConflictWhenUpdatingCapacityBelowJoinedParticipantCount() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, firstParticipant),
                    ParticipantTestFactory.createJoined(event, secondParticipant)
            ));

            var request = createEventUpdateRequestCapacityOnly();

            update(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).contains(
                                "Capacity cannot be lower than the number of registered participants"
                        );
                    });
        }

        @Test
        void shouldReturnOkWhenUpdatingCapacityBelowRemovedParticipantCount() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, firstParticipant),
                    ParticipantTestFactory.createRemoved(event, secondParticipant)
            ));

            var request = createEventUpdateRequestCapacityOnly();

            update(request)
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.capacity()).isEqualTo(1);
                    });

            assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                    .hasValueSatisfying(event -> assertThat(event.getCapacity()).isEqualTo(1));
        }

        private static EventUpdateRequest createEventUpdateRequestCapacityOnly() {
            return new EventUpdateRequest(
                    null, JsonNullable.undefined(), JsonNullable.undefined(),
                    JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.of(1),
                    JsonNullable.undefined(), JsonNullable.undefined()
            );
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserIsJoinedParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        AuthenticatedUser participant = createAuthenticatedUser(2L, "Jane", "Doe");
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));
        EventUpdateRequest request = createEventUpdateRequestTitleOnly();

        EventTestAssertions.expectEventNotFound(update(request, participant.accessToken()));
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        var request = createEventUpdateRequestTitleOnly();

        EventTestAssertions.expectEventNotFound(update(request, accessToken, 999999L));
    }

    private static EventUpdateRequest createEventUpdateRequestTitleOnly() {
        return new EventUpdateRequest(
                "Updated Event", JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined(),
                JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined(), JsonNullable.undefined()
        );
    }

    private RestTestClient.ResponseSpec update(Object body) {
        return update(body, accessToken);
    }

    private RestTestClient.ResponseSpec update(Object body, String accessToken) {
        return update(body, accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec update(Object body, String accessToken, Long publicId) {
        return restTestClient.patch()
                .uri(eventPath(publicId))
                .headers(httpHeaders -> {
                    httpHeaders.setBearerAuth(accessToken);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                })
                .body(body)
                .exchange();
    }
}
