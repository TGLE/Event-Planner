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
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import com.tgle.planner.invitation.infrastructure.persistence.repository.InvitationJpaRepository;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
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

    @Test
    void shouldReturnOkWhenRequestIsValid() {
        event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
        createJoinedParticipant();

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

        assertThat(awaitNotifications()).isEmpty();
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
    class UpdatingEventTimesTests {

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
            createJoinedParticipant();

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

            assertThat(awaitNotifications())
                    .singleElement()
                    .satisfies(saved -> {
                        assertThat(saved.getRecipient().getId()).isEqualTo(user.getId());
                        assertThat(saved.getType()).isEqualTo(NotificationType.EVENT_RESCHEDULED);
                        assertThat(saved.getMessage()).contains("Test Event has been rescheduled. " +
                                "It now starts 1 Aug 2026, 03:00 UTC and ends 1 Aug 2026, 05:00 UTC");
                    });
        }

        @Test
        void shouldReturnOkAndBadRequestWhenUpdatingStartTimeAroundCheckInWindow() {
            createJoinedParticipant();

            var firstRequest = eventUpdateRequest()
                    .withStartTime(testClock.instant().plus(Duration.ofHours(3))).build();

            update(firstRequest).expectStatus().isOk();

            assertThat(awaitNotifications()).hasSize(1);
            notificationJpaRepository.deleteAll();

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

            assertThat(awaitNotifications()).isEmpty();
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

            assertEventNotifications(NotificationType.EVENT_RESCHEDULED, List.of(user), List.of(organizer));
        }

        @Nested
        class UpdatingParticipantTests {

            private UserEntity otherParticipant;

            @BeforeEach
            void setUpParticipant() {
                createJoinedParticipant();
            }

            @Nested
            class UpdatingCapacityTests {

                @Test
                void shouldReturnConflictWhenUpdatingCapacityBelowJoinedParticipantCount() {
                    otherParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
                    participantJpaRepository.save(ParticipantTestFactory.createJoined(event, otherParticipant));

                    update(eventUpdateRequest().withCapacity(1).build())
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
                    otherParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
                    participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, otherParticipant));

                    update(eventUpdateRequest().withCapacity(1).build())
                            .expectStatus().isOk()
                            .expectBody(EventResponse.class)
                            .value(response -> {
                                assertThat(response).isNotNull();
                                assertThat(response.capacity()).isEqualTo(1);
                            });

                    assertThat(eventJpaRepository.findByPublicId(event.getPublicId()))
                            .hasValueSatisfying(event -> assertThat(event.getCapacity()).isEqualTo(1));
                }
            }

            @Nested
            class NotificationTests {

                @Test
                void shouldReturnOkWhenOnlyNotifyingJoinedParticipant() {
                    otherParticipant = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
                    participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, otherParticipant));

                    update(eventUpdateRequestTitleOnly()).expectStatus().isOk();

                    assertEventNotifications(NotificationType.EVENT_UPDATED, List.of(user),
                            List.of(otherParticipant, organizer), "Updated Event");
                }

                @Test
                void shouldReturnOkWhenNotifyingParticipantWithMultipleChanges() {
                    var request = eventUpdateRequest()
                            .withTitle("Updated Title")
                            .withLocation("Updated location")
                            .withDescription("Updated description").build();

                    update(request).expectStatus().isOk();

                    assertEventNotifications(NotificationType.EVENT_UPDATED, List.of(user),
                            List.of(organizer), "Updated Title has been updated: title, location, description.");
                }

                @Test
                void shouldReturnOkWhenNotNotifyingParticipantForResentField() {
                    update(eventUpdateRequest().withTitle(event.getTitle()).build()).expectStatus().isOk();

                    assertThat(awaitNotifications()).isEmpty();
                }

                @Test
                void shouldReturnOkWhenNotNotifyingParticipantForNonValuableChanges() {
                    var request = eventUpdateRequest()
                            .withCapacity(100)
                            .withVisibility(EventVisibility.PRIVATE)
                            .withEntryType(EventEntryType.FREE).build();

                    update(request).expectStatus().isOk();

                    assertThat(awaitNotifications()).isEmpty();
                }

                @Nested
                class ReschedulingEventTimesTests {

                    @Test
                    void shouldReturnOkWhenStartTimeChanges() {
                        var request = eventUpdateRequest()
                                .withStartTime(event.getStartTime().plus(Duration.ofMinutes(30))).build();

                        update(request).expectStatus().isOk();

                        assertEventNotifications(NotificationType.EVENT_RESCHEDULED, List.of(user), List.of(organizer));
                    }

                    @Test
                    void shouldReturnOkWhenEndTimeChanges() {
                        var request = eventUpdateRequest()
                                .withStartTime(testClock.instant().plus(Duration.ofHours(1))).build();

                        update(request).expectStatus().isOk();

                        assertEventNotifications(NotificationType.EVENT_RESCHEDULED, List.of(user), List.of(organizer));
                    }

                    @Test
                    void shouldReturnOkWhenTitleAndStartTimeChangeTogether() {
                        var request = eventUpdateRequest()
                                .withTitle("Updated Event")
                                .withStartTime(testClock.instant().plus(Duration.ofMinutes(30))).build();

                        update(request).expectStatus().isOk();

                        assertThat(awaitNotifications())
                                .singleElement()
                                .satisfies(saved -> {
                                    assertThat(saved.getRecipient().getId()).isEqualTo(user.getId());
                                    assertThat(saved.getType()).isEqualTo(NotificationType.EVENT_RESCHEDULED);
                                    assertThat(saved.getMessage())
                                            .startsWith("Updated Event has been rescheduled. ")
                                            .endsWith("Also updated title.");
                                });
                    }

                    @Test
                    void shouldReturnOkWhenNotifyingOnlyValidUsers() {
                        UserEntity declinedUser = UserTestFactory.createPrivateUser(3L, "John", "Smith");
                        UserEntity expiredUser = UserTestFactory.createPrivateUser(4L, "John", "Pork");
                        userJpaRepository.saveAll(List.of(expiredUser, declinedUser));
                        invitationJpaRepository.saveAll(List.of(
                                InvitationTestFactory.createPending(event, user),
                                InvitationTestFactory.createDeclined(event, declinedUser),
                                InvitationTestFactory.createExpired(event, expiredUser)
                        ));

                        update(eventUpdateRequestTitleOnly()).expectStatus().isOk();

                        assertEventNotifications(NotificationType.EVENT_UPDATED, List.of(user),
                                List.of(declinedUser, expiredUser, organizer), "Updated Event");
                    }

                    @Test
                    void shouldReturnOkWhenUnchangedFieldsAreResent() {
                        var request = eventUpdateRequest()
                                .withTitle(event.getTitle())
                                .withTimeRange(event.getStartTime(), event.getEndTime()).build();

                        update(request).expectStatus().isOk();

                        assertThat(awaitNotifications()).isEmpty();
                    }
                }
            }
        }
    }

    @Nested
    class EventIsInvalidStateTests {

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
    class EventIsCancelledTests {

        @BeforeEach
        void setUpCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
        }

        @Test
        void shouldReturnOkWhenOnlyDescriptionIsProvided() {
            createJoinedParticipant();

            update(eventUpdateRequest().withDescription("Updated description").build())
                    .expectStatus().isOk()
                    .expectBody(EventResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.description()).isEqualTo("Updated description");
                    });

            assertThat(eventJpaRepository.findById(event.getId()))
                    .hasValueSatisfying(event -> assertThat(event.getDescription()).isEqualTo("Updated description"));

            assertEventNotifications(NotificationType.EVENT_UPDATED, List.of(user), List.of(organizer));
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
    class UserIsNotOrganizerTests {

        @BeforeEach
        void setUpOtherUser() {
            user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            accessToken = accessTokenFor(user);
        }

        @Test
        void shouldReturnNotFoundForDraftPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            ErrorTestAssertions.expectNotFound(update(eventUpdateRequestTitleOnly()), "Event");
        }

        @Test
        void shouldReturnNotFoundForDraftPublic() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            ErrorTestAssertions.expectNotFound(update(eventUpdateRequestTitleOnly()), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

            ErrorTestAssertions.expectNotFound(update(eventUpdateRequestTitleOnly()), "Event");
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            EventTestAssertions.expectEventForbidden(update(eventUpdateRequestTitleOnly()));
            assertThat(awaitNotifications()).isEmpty();
        }

        @Test
        void shouldReturnNotFoundWhenUserIsJoinedParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            ErrorTestAssertions.expectNotFound(update(eventUpdateRequestTitleOnly()), "Event");
        }
    }

    @Nested
    class UpdatingEntryTypeTests {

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
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        ErrorTestAssertions.expectNotFound(update(eventUpdateRequestTitleOnly(), 999999L), "Event");
    }

    private void createJoinedParticipant() {
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
    }

    private EventUpdateRequest eventUpdateRequestTitleOnly() {
        return eventUpdateRequest().withTitle("Updated Event").build();
    }

    private EventUpdateRequestBuilder eventUpdateRequest() {
        return EventUpdateRequestBuilder.anEmptyEventUpdateRequest();
    }

    private RestTestClient.ResponseSpec update(Object body) {
        return update(body, event.getPublicId());
    }

    private RestTestClient.ResponseSpec update(Object body, Long publicId) {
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
