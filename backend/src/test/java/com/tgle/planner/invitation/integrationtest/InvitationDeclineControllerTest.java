package com.tgle.planner.invitation.integrationtest;

import com.tgle.planner.config.TimeTestConfig;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.InvitationTestAssertions;
import com.tgle.planner.invitation.baseintegration.BaseUserInvitationControllerTest;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.invitation.presentation.dto.response.InvitationResponse;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

public class InvitationDeclineControllerTest extends BaseUserInvitationControllerTest {

    @Test
    void shouldReturnOkWhenDecliningPendingInvite() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        decline()
                .expectStatus().isOk()
                .expectBody(InvitationResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.eventPublicId()).isEqualTo(user.getPublicId());
                    assertThat(response.status()).isEqualTo(InvitationStatus.DECLINED);
                });

        assertThat(invitationJpaRepository.findAll())
                .singleElement()
                .satisfies(invitation -> {
                    assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.DECLINED);
                    assertThat(invitation.getRespondedAt()).isNotNull();
                });

        assertThat(participantJpaRepository.findAll().isEmpty());
    }

    @Test
    void shouldReturnOkWhenDecliningOnCancelledEvent() {
        event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        decline()
                .expectStatus().isOk();
    }

    @Test
    void shouldReturnOkWhenDecliningPendingInviteAsRemovedParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        decline()
                .expectStatus().isOk()
                .expectBody(InvitationResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.eventPublicId()).isEqualTo(user.getPublicId());
                    assertThat(response.status()).isEqualTo(InvitationStatus.DECLINED);
                });

        assertThat(participantJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                .hasValueSatisfying(participant ->
                        assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.REMOVED));
    }

    @Test
    void shouldReturnNotFoundWhenNoInvitation() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        InvitationTestAssertions.expectInvitationNotFound(decline());
    }

    @Test
    void shouldReturnNotFoundWhenEventIsDeleted() {
        event = eventJpaRepository.save(EventTestFactory.createDeletedPublishedPublic(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        EventTestAssertions.expectEventNotFound(decline());
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        EventTestAssertions.expectEventNotFound(decline(accessToken, 999999L));
    }

    @Test
    void shouldReturnConflictWhenUserAlreadyAccepted() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createAccepted(event, user));

        ErrorTestAssertions.expectConflict(decline(), "Invitation has already been accepted");
    }

    @Test
    void shouldReturnConflictWhenUserAlreadyDeclined() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createDeclined(event, user));

        ErrorTestAssertions.expectConflict(decline(), "Invitation has already been declined");
    }

    @Test
    void shouldReturnConflictWhenInvitationIsExpired() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createExpired(event, user));

        ErrorTestAssertions.expectConflict(decline(), "Invitation has expired");
    }

    private RestTestClient.ResponseSpec decline() {
        return decline(accessToken);
    }

    private RestTestClient.ResponseSpec decline(String accessToken) {
        return decline(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec decline(String accessToken, Long eventPublicId) {
        return restTestClient.post()
                .uri(declinePath(eventPublicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String declinePath(Long eventPublicId) {
        return userInvitationPath(eventPublicId) + "/decline";
    }
}
