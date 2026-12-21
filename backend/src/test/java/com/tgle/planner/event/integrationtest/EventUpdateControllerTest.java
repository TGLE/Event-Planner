package com.tgle.planner.event.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.event.builder.EventUpdateRequestBuilder;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.domain.enums.EventState;
import com.tgle.planner.event.domain.enums.EventStatus;
import com.tgle.planner.event.domain.enums.EventVisibility;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.event.presentation.dto.request.EventUpdateRequest;
import com.tgle.planner.event.presentation.dto.response.EventResponse;
import com.tgle.planner.helpers.AuthenticatedUser;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import com.tgle.planner.invitation.infrastructure.persistence.repository.InvitationJpaRepository;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class EventUpdateControllerTest extends BaseEventControllerTest {

    @Autowired
    private InvitationJpaRepository invitationJpaRepository;

    @Autowired
    private TicketTypeJpaRepository ticketTypeJpaRepository;

    @Test
    void shouldReturnOkWhenRequestIsValid() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

        var request = eventUpdateRequest()
                .withTitle("Updated Event")
                .withLocation("Updated location")
                .withCapacity(100)
                .withEntryType(EventEntryType.TICKET_REQUIRED)
                .build();

        update(request)
                .expectStatus().isOk()
                .expectBody(EventResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.publicId()).isEqualTo(1L);
                    assertThat(response.title()).isEqualTo("Updated Event");
                    assertThat(response.location()).isEqualTo("Updated location");
                    assertThat(response.description()).isEqualTo("This is a test event");
                    assertThat(response.startTime()).isEqualTo(TestClock.DEFAULT_NOW.plus(Duration.ofHours(1)));
                    assertThat(response.endTime()).isEqualTo(TestClock.DEFAULT_NOW.plus(Duration.ofHours(2)));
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

        update(eventUpdateRequest().build())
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

        @BeforeEach
        void setUpEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        }

        @Test
        void shouldReturnBadRequestForDraftWhenTimeRangeIsInvalid() {
            var request = eventUpdateRequest()
                    .withTimeRangeIn(Duration.ofHours(2), Duration.ofHours(1)).build();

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
            var request = eventUpdateRequest()
                    .withTimeRangeIn(Duration.ofHours(1), Duration.ofHours(1)).build();

            update(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsEntry("updateTimeRange", "Invalid time range");
                    });
        }
    }

    @Nested
    class PublishedPublicEventUpdateTests {

        @BeforeEach
        void setUpPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .startTime(testClock.instant().plus(Duration.ofHours(2)).plusSeconds(1))
                    .endTime(testClock.instant().plus(Duration.ofHours(4)))
                    .build());
        }

        @Test
        void shouldReturnBadRequestWhenClearingRequiredFields() {
            var request = eventUpdateRequest()
                    .withLocation(null)
                    .withStartTime(null)
                    .withEndTime(null)
                    .build();

            update(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details())
                                .contains("Location cannot be cleared for a published event")
                                .contains("Start time cannot be cleared for a published event")
                                .contains("End time cannot be cleared for a published event");
                    });
        }

        @Test
        void shouldReturnOkWhenUpdatingStartTimeAndEndTimeBeforeCheckInWindow() {
            Instant newStartTime = testClock.instant().plus(Duration.ofHours(3));
            Instant newEndTime = testClock.instant().plus(Duration.ofHours(5));

            update(eventUpdateRequest().withTimeRange(newStartTime, newEndTime).build())
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.startTime()).isEqualTo(newStartTime);
                        assertThat(response.endTime()).isEqualTo(newEndTime);
                    });

            assertThat(eventJpaRepository.findById(event.getId()))
                    .hasValueSatisfying(savedEvent -> {
                        assertThat(savedEvent.getStartTime()).isEqualTo(newStartTime);
                        assertThat(savedEvent.getEndTime()).isEqualTo(newEndTime);
                    });
        }

        @Test
        void shouldReturnOkAndBadRequestWhenUpdatingStartTimeAroundCheckInWindow() {
            var firstRequest = eventUpdateRequest()
                    .withStartTime(testClock.instant().plus(Duration.ofHours(3))).build();

            update(firstRequest).expectStatus().isOk();

            testClock.advance(Duration.ofHours(1));
            accessToken = accessTokenFor(organizer);

            var secondRequest = eventUpdateRequest()
                    .withStartTime(testClock.instant().plus(Duration.ofHours(4))).build();

            update(secondRequest)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).contains("Start time cannot be changed once check-in has opened");
                    });
        }

        @Test
        void shouldReturnOkAndBadRequestWhenUpdatingEndTimeBeforeAndAfterEventEnds() {
            testClock.advance(Duration.ofHours(3));
            accessToken = accessTokenFor(organizer);

            var firstRequest = eventUpdateRequest()
                    .withEndTime(testClock.instant().plus(Duration.ofHours(2))).build();

            update(firstRequest).expectStatus().isOk();

            testClock.advance(Duration.ofHours(2));
            accessToken = accessTokenFor(organizer);

            var secondRequest = eventUpdateRequest()
                    .withEndTime(testClock.instant().plus(Duration.ofHours(1))).build();

            update(secondRequest)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).contains("End time cannot be changed once the event has ended");
                    });
        }

        @Test
        void shouldReturnBadRequestWhenEndTimeIsAtOrBeforeExistingStartTime() {
            var request = eventUpdateRequest()
                    .withEndTimeIn(Duration.ofHours(1)).build();

            update(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).contains("End time must be after start time");
                    });
        }

        @Test
        void shouldReturnOkWhenReschedulingEventWhileKeepingInvitationExpiryUnchanged() {
            UserEntity user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            InvitationEntity invitation = invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            Instant newStartTime = testClock.instant().plus(Duration.ofHours(4));
            Instant newEndTime = testClock.instant().plus(Duration.ofHours(6));

            update(eventUpdateRequest().withTimeRange(newStartTime, newEndTime).build()).expectStatus().isOk();

            assertThat(invitationJpaRepository.findById(invitation.getId()))
                    .hasValueSatisfying(saved -> {
                        assertThat(saved.getExpiresAt()).isEqualTo(invitation.getExpiresAt());
                        assertThat(saved.getStatus()).isEqualTo(InvitationStatus.PENDING);
                    });
        }
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnConflictWhenEventIsDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            var request = eventUpdateRequestTitleOnly();

            ErrorTestAssertions.expectConflict(update(request), "Cannot update an event that is deleted");
        }

        @Test
        void shouldReturnConflictWhenEventIsFinished() {
            event = eventJpaRepository.save(EventTestFactory.createFinished(1L, organizer));
            var request = eventUpdateRequestTitleOnly();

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
            var request = eventUpdateRequest()
                    .withDescription("Updated description").build();

            update(request)
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.description()).isEqualTo("Updated description");
                    });

            assertThat(eventJpaRepository.findById(event.getId()))
                    .hasValueSatisfying(event -> assertThat(event.getDescription()).isEqualTo("Updated description"));
        }

        @Test
        void shouldReturnConflictWhenOnlyTitleIsProvided() {
            var request = eventUpdateRequestTitleOnly();

            ErrorTestAssertions.expectConflict(update(request), "Only the description can be changed");
        }

        @Test
        void shouldReturnConflictWhenTitleAndDescriptionAreProvided() {
            var request = eventUpdateRequest()
                    .withTitle("Update Event")
                    .withDescription("Updated description")
                    .build();

            ErrorTestAssertions.expectConflict(update(request), "Only the description can be changed");
        }
    }

    @Nested
    class WhenUserIsNotOrganizer {

        @BeforeEach
        void setUpOtherUser() {
            accessToken = accessTokenFor(2L);
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            EventTestAssertions.expectEventNotFound(update(eventUpdateRequestTitleOnly()));
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(update(eventUpdateRequestTitleOnly()));
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            EventTestAssertions.expectEventNotFound(update(eventUpdateRequestTitleOnly()));
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventForbidden(update(eventUpdateRequestTitleOnly()));
        }
    }

    @Nested
    class WhenUpdatingParticipantCapacity {
        private UserEntity firstParticipant;
        private UserEntity secondParticipant;

        @BeforeEach
        void setUpParticipants() {
            firstParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                    2L, "John", "Smith"));
            secondParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                    3L, "Jane", "Doe"));
        }

        @Test
        void shouldReturnConflictWhenUpdatingCapacityBelowJoinedParticipantCount() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, firstParticipant),
                    ParticipantTestFactory.createJoined(event, secondParticipant)
            ));

            update(eventUpdateRequestCapacityOnly())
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

            update(eventUpdateRequestCapacityOnly())
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.capacity()).isEqualTo(1);
                    });

            assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                    .hasValueSatisfying(event -> assertThat(event.getCapacity()).isEqualTo(1));
        }

        private EventUpdateRequest eventUpdateRequestCapacityOnly() {
            return eventUpdateRequest().withCapacity(1).build();
        }
    }

    @Nested
    class WhenUpdatingEntryType {

        @BeforeEach
        void setUpTicketRequiredEvent() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
        }

        @Test
        void shouldReturnOkWhenSwitchingToFreeWhenNoTicketTypesExist() {
            update(eventUpdateRequestEntryTypeOnly(EventEntryType.FREE)).expectStatus().isOk();
        }

        @Test
        void shouldReturnOkWhenKeepingTicketRequiredWhileTicketTypesExist() {
            update(eventUpdateRequestEntryTypeOnly(EventEntryType.TICKET_REQUIRED)).expectStatus().isOk();
        }

        @Test
        void shouldReturnConflictWhenSwitchingToFreeWithActiveTicketTypes() {
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(update(eventUpdateRequestEntryTypeOnly(EventEntryType.FREE)),
                    "Cannot change the entry type while the event has ticket types");
            assertEntryTypeUnchanged(event.getPublicId(), EventEntryType.TICKET_REQUIRED);
        }

        @Test
        void shouldReturnConflictWhenSwitchingToFreeWithArchivedTicketTypes() {
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createArchived(1L, event));

            ErrorTestAssertions.expectConflict(update(eventUpdateRequestEntryTypeOnly(EventEntryType.FREE)),
                    "Cannot change the entry type while the event has ticket types");
            assertEntryTypeUnchanged(event.getPublicId(), EventEntryType.TICKET_REQUIRED);
        }

        private EventUpdateRequest eventUpdateRequestEntryTypeOnly(EventEntryType entryType) {
            return eventUpdateRequest().withEntryType(entryType).build();
        }

        private void assertEntryTypeUnchanged(Long publicId, EventEntryType entryType) {
            assertThat(eventJpaRepository.findByPublicId(publicId))
                    .map(EventEntity::getEntryType)
                    .contains(entryType);
        }
    }

    @Test
    void shouldReturnNotFoundWhenUserIsJoinedParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        AuthenticatedUser participant = createAuthenticatedUser(2L, "Jane", "Doe");
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant.user()));
        EventUpdateRequest request = eventUpdateRequestTitleOnly();

        EventTestAssertions.expectEventNotFound(update(request, participant.accessToken()));
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        EventTestAssertions.expectEventNotFound(update(eventUpdateRequestTitleOnly(), accessToken, 999999L));
    }

    private EventUpdateRequest eventUpdateRequestTitleOnly() {
        return eventUpdateRequest().withTitle("Updated event").build();
    }

    private EventUpdateRequestBuilder eventUpdateRequest() {
        return EventUpdateRequestBuilder.anEmptyEventUpdateRequest();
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
