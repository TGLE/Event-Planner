package com.tgle.planner.invitation.integrationtest;

import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.invitation.baseintegration.BaseOrganizerInvitationControllerTest;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.notification.domain.enums.NotificationType;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class InvitationRevokeControllerTest extends BaseOrganizerInvitationControllerTest {

    @Nested
    class UserIsOrganizerTests {

        @BeforeEach
        void setUpPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        }

        @Test
        void shouldReturnNoContentWhenRevokingPendingInvitationForOneUser() {
            UserEntity unaffectedUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, unaffectedUser));

            revokeInvitation()
                    .expectStatus().isNoContent();

            assertThat(invitationJpaRepository.findAll())
                    .singleElement()
                    .satisfies(invitation -> assertThat(invitation.getInvitee().getId()).isEqualTo(unaffectedUser.getId()));

            assertInvitationNotification(user, NotificationType.INVITATION_REVOKED);
        }

        @Test
        void shouldReturnNoContentWhenRevokingExpiredPendingInvitation() {
            invitationJpaRepository.save(InvitationTestFactory.createExpired(event, user));

            revokeInvitation()
                    .expectStatus().isNoContent();

            assertThat(invitationJpaRepository.findAll()).isEmpty();
            assertThat(awaitNotifications()).isEmpty();
        }

        @Test
        void shouldReturnConflictWhenInvitationAlreadyAccepted() {
            invitationJpaRepository.save(InvitationTestFactory.createAccepted(event, user));

            ErrorTestAssertions.expectConflict(revokeInvitation(), "Only pending invitations can be revoked");

            assertThat(awaitNotifications()).isEmpty();
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            ErrorTestAssertions.expectNotFound(revokeInvitation(999999L, user.getPublicId()), "Event");
        }

        @Nested
        class UserDoesNotExistTests {

            @Test
            void shouldReturnNotFoundForUnknownUserPublicId() {
                ErrorTestAssertions.expectNotFound(revokeInvitation(event.getPublicId(), 999999L), "Invitation");
            }

            @Test
            void shouldReturnNotFoundForNonInvitedUser() {
                ErrorTestAssertions.expectNotFound(revokeInvitation(), "Invitation");

                assertThat(awaitNotifications()).isEmpty();
            }

            @Test
            void shouldReturnNotFoundForOrganizer() {
                ErrorTestAssertions.expectNotFound(revokeInvitation(event.getPublicId(), organizer.getPublicId()), "Invitation");
            }
        }
    }

    @Nested
    class UserIsNotOrganizerTests {

        @BeforeEach
        void setUpOtherAccessToken() {
            accessToken = accessTokenFor(user);
        }

        @Test
        void shouldReturnNotFoundForDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            ErrorTestAssertions.expectNotFound(revokeInvitation(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            ErrorTestAssertions.expectNotFound(revokeInvitation(), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivateAsNonParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            ErrorTestAssertions.expectNotFound(revokeInvitation(), "Event");
        }

        @Test
        void shouldReturnForbiddenForPublishedPrivateAsParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            EventTestAssertions.expectEventForbidden(revokeInvitation());
        }

        @Test
        void shouldReturnForbiddenForPublishedPublic() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
            EventTestAssertions.expectEventForbidden(revokeInvitation());
            assertThat(invitationJpaRepository.findAll())
                    .singleElement()
                    .satisfies(invitation -> assertThat(invitation.getInvitee().getId()).isEqualTo(user.getId()));

            assertThat(awaitNotifications()).isEmpty();
        }
    }

    private RestTestClient.ResponseSpec revokeInvitation() {
        return revokeInvitation(user.getPublicId());
    }

    private RestTestClient.ResponseSpec revokeInvitation(Long userPublicId) {
        return revokeInvitation(event.getPublicId(), userPublicId);
    }

    private RestTestClient.ResponseSpec revokeInvitation(Long eventPublicId, Long userPublicId) {
        return restTestClient.delete()
                .uri(revokeInvitationPath(eventPublicId, userPublicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String revokeInvitationPath(Long eventPublicId, Long userPublicId) {
        return invitationPath(eventPublicId) + "/" + userPublicId;
    }
}
