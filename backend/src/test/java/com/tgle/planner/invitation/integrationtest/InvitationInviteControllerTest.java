package com.tgle.planner.invitation.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.invitation.baseintegration.BaseOrganizerInvitationControllerTest;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.domain.enums.InviteeOutcome;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.invitation.infrastructure.persistence.entity.InvitationEntity;
import com.tgle.planner.invitation.presentation.dto.request.InviteRequest;
import com.tgle.planner.invitation.presentation.dto.response.InvitationBatchResponse;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

public class InvitationInviteControllerTest extends BaseOrganizerInvitationControllerTest {

    @Nested
    class TheInviteIsSuccessfulTests {

        @BeforeEach
        void setUpPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        }

        @Test
        void shouldReturnOkWhenInvitingUser() {
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            assertSuccessfulInvite(invite(request));

            assertThat(invitationJpaRepository.findByEventIdAndInviteeId(event.getId(), user.getId()))
                    .hasValueSatisfying(invitation -> {
                        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
                        assertThat(invitation.getExpiresAt()).isBeforeOrEqualTo(event.getStartTime());
                    });
        }

        @Test
        void shouldReturnOkWhenInvitingUsersWithDifferentOutcomes() {
            UserEntity joinedUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            UserEntity pendingUser = userJpaRepository.save(UserTestFactory.createPrivateUser(4L, "John", "Snow"));
            UserEntity secondInvitee = userJpaRepository.save(UserTestFactory.createPrivateUser(5L, "John", "Pork"));

            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, joinedUser));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, pendingUser));
            Long unknownUserPublicId = 999999L;
            String inviteMessage = "Join event!";
            var request = new InviteRequest(List.of(
                    user.getPublicId(),
                    unknownUserPublicId,
                    organizer.getPublicId(),
                    joinedUser.getPublicId(),
                    pendingUser.getPublicId(),
                    secondInvitee.getPublicId()),
                    inviteMessage
            );

            invite(request)
                    .expectStatus().isOk()
                    .expectBody(InvitationBatchResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.results())
                                .extracting(
                                        InvitationBatchResponse.InviteeResponse::userPublicId,
                                        InvitationBatchResponse.InviteeResponse::outcome
                                )
                                .containsExactly(
                                        tuple(user.getPublicId(), InviteeOutcome.INVITED),
                                        tuple(unknownUserPublicId, InviteeOutcome.USER_NOT_FOUND),
                                        tuple(organizer.getPublicId(), InviteeOutcome.IS_ORGANIZER),
                                        tuple(joinedUser.getPublicId(), InviteeOutcome.ALREADY_PARTICIPANT),
                                        tuple(pendingUser.getPublicId(), InviteeOutcome.ALREADY_INVITED),
                                        tuple(secondInvitee.getPublicId(), InviteeOutcome.INVITED)
                                );
                    });

            assertThat(invitationJpaRepository.findAllByEventId(event.getId()))
                    .extracting(
                            invitation -> invitation.getInvitee().getId(),
                            InvitationEntity::getMessage, InvitationEntity::getStatus)
                    .containsExactlyInAnyOrder(
                            tuple(user.getId(), inviteMessage, InvitationStatus.PENDING),
                            tuple(secondInvitee.getId(), inviteMessage, InvitationStatus.PENDING),
                            tuple(pendingUser.getId(), null, InvitationStatus.PENDING)
                    );

            assertEventNotifications(
                    NotificationType.INVITATION_RECEIVED,
                    List.of(user, secondInvitee),
                    List.of(organizer, joinedUser, pendingUser)
            );
        }

        @Test
        void shouldReturnOkWhenReinvitingDeclinedInvitation() {
            invitationJpaRepository.save(InvitationTestFactory.createDeclined(event, user));
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            assertSuccessfulInvite(invite(request));

            assertThat(invitationJpaRepository.findByEventIdAndInviteeId(event.getId(), user.getId()))
                    .hasValueSatisfying(invitation -> {
                        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
                        assertThat(invitation.getExpiresAt()).isBeforeOrEqualTo(event.getStartTime());
                        assertThat(invitation.getRespondedAt()).isNull();
                    });

            assertInvitationNotification(user, NotificationType.INVITATION_RECEIVED);
        }

        @Test
        void shouldReturnOkWhenReinvitingRemovedParticipant() {
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
            invitationJpaRepository.save(InvitationTestFactory.createDeclined(event, user));
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            assertSuccessfulInvite(invite(request));

            assertThat(invitationJpaRepository.findByEventIdAndInviteeId(event.getId(), user.getId()))
                    .hasValueSatisfying(invitation -> {
                        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
                        assertThat(invitation.getExpiresAt()).isBeforeOrEqualTo(event.getStartTime());
                        assertThat(invitation.getRespondedAt()).isNull();
                    });
        }

        @Test
        void shouldReturnOkWhenReinvitingExpiredInvitation() {
            invitationJpaRepository.save(InvitationTestFactory.createExpired(event, user));
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            assertSuccessfulInvite(invite(request));

            assertThat(invitationJpaRepository.findAll())
                    .singleElement()
                    .satisfies(invitation -> {
                        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
                        assertThat(invitation.getExpiresAt()).isAfter(TestClock.DEFAULT_NOW);
                        assertThat(invitation.getRespondedAt()).isNull();
                    });

            assertInvitationNotification(user, NotificationType.INVITATION_RECEIVED);
        }

        @Test
        void shouldReturnOkWhenInvitingDuplicateUsers() {
            Long userPublicId = user.getPublicId();
            var request = new InviteRequest(List.of(userPublicId, userPublicId), "Join event!");

            assertSuccessfulInvite(invite(request));
        }

        private void assertSuccessfulInvite(RestTestClient.ResponseSpec responseSpec) {
            responseSpec
                    .expectStatus().isOk()
                    .expectBody(InvitationBatchResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.results())
                                .singleElement()
                                .satisfies(result -> {
                                    assertThat(result.userPublicId()).isEqualTo(user.getPublicId());
                                    assertThat(result.outcome()).isEqualTo(InviteeOutcome.INVITED);
                                });
                    });
        }
    }

    @Nested
    class UserIsNotOrganizerTests {

        @BeforeEach
        void setUpOtherAccessToken() {
            accessToken = accessTokenFor(user);
        }

        @Test
        void shouldReturnNotFoundForDraft() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            ErrorTestAssertions.expectNotFound(invite(request), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            ErrorTestAssertions.expectNotFound(invite(request), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            ErrorTestAssertions.expectNotFound(invite(request), "Event");
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            EventTestAssertions.expectEventForbidden(invite(request));

            assertThat(awaitNotifications()).isEmpty();
        }

        @Test
        void shouldReturnForbiddenForPublishedPrivateAsJoinedParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            var request = new InviteRequest(List.of(user.getPublicId()), "Join event!");

            EventTestAssertions.expectEventForbidden(invite(request));
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            var request = new InviteRequest(List.of(999999L), "Join event!");

            ErrorTestAssertions.expectNotFound(invite(request), "Event");
        }
    }

    @Nested
    class UserIsOrganizerTests {

        private InviteRequest request;

        @BeforeEach
        void setUpRequest() {
            request = new InviteRequest(List.of(user.getPublicId()), "Join event!");
        }

        @Test
        void shouldReturnConflictForDraft() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            ErrorTestAssertions.expectConflict(invite(request), "Only published events can be joined");
        }

        @Test
        void shouldReturnConflictForCancelled() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));

            ErrorTestAssertions.expectConflict(invite(request), "Only published events can be joined");
        }

        @Test
        void shouldReturnConflictWhenEventHasEnded() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .startTime(testClock.instant().minus(Duration.ofHours(2)))
                    .endTime(testClock.instant().minus(Duration.ofHours(1))).build());

            ErrorTestAssertions.expectConflict(invite(request), "Only published events can be joined");

            assertThat(awaitNotifications()).isEmpty();
        }
    }

    private RestTestClient.ResponseSpec invite(Object body) {
        return invite(body, event.getPublicId());
    }

    private RestTestClient.ResponseSpec invite(Object body, Long eventPublicId) {
        return restTestClient.post()
                .uri(invitationPath(eventPublicId))
                .headers(httpHeaders -> {
                    httpHeaders.setBearerAuth(accessToken);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                })
                .body(body)
                .exchange();
    }
}
