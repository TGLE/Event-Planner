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
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

public class InvitationAcceptControllerTest extends BaseUserInvitationControllerTest {

    @Test
    void shouldReturnOkWhenAcceptingPendingInvite() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        accept()
                .expectStatus().isOk()
                .expectBody(InvitationResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.eventPublicId()).isEqualTo(user.getPublicId());
                    assertThat(response.status()).isEqualTo(InvitationStatus.ACCEPTED);
                });

        assertThat(invitationJpaRepository.findAll())
                .singleElement()
                .satisfies(invitation -> {
                    assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
                    assertThat(invitation.getRespondedAt()).isNotNull();
                });
    }

    @Test
    void shouldReturnOkWhenAcceptingPendingInviteAsRemovedParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        accept()
                .expectStatus().isOk()
                .expectBody(InvitationResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.eventPublicId()).isEqualTo(user.getPublicId());
                    assertThat(response.status()).isEqualTo(InvitationStatus.ACCEPTED);
                });

        assertThat(participantJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                .hasValueSatisfying((participant ->
                        assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.JOINED)));
    }

    @Test
    void shouldReturnNotFoundWhenNoInvitation() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        InvitationTestAssertions.expectInvitationNotFound(accept());
    }

    @Test
    void shouldReturnNotFoundWhenEventIsDeleted() {
        event = eventJpaRepository.save(EventTestFactory.createDeletedPublishedPublic(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        EventTestAssertions.expectEventNotFound(accept());
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        EventTestAssertions.expectEventNotFound(accept(accessToken, 999999L));
    }

    @Test
    void shouldReturnConflictWhenUserAlreadyAccepted() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createAccepted(event, user));

        ErrorTestAssertions.expectConflict(accept(), "Invitation has already been accepted");
    }

    @Test
    void shouldReturnConflictWhenUserAlreadyDeclined() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createDeclined(event, user));

        ErrorTestAssertions.expectConflict(accept(), "Invitation has already been declined");
    }

    @Test
    void shouldReturnConflictWhenInvitationIsExpired() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createExpired(event, user));

        ErrorTestAssertions.expectConflict(accept(), "Invitation has expired");
    }

    @Test
    void shouldReturnConflictWhenEventIsCancelled() {
        event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        ErrorTestAssertions.expectConflict(accept(), "Only published events can be joined");
    }

    @Test
    void shouldReturnConflictWhenEventCapacityIsFull() {
        event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                .capacity(1)
                .build());
        UserEntity participant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                3L, "John", "Snow"));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        ErrorTestAssertions.expectConflict(accept(), "The event is full");
    }

    private RestTestClient.ResponseSpec accept() {
        return accept(accessToken);
    }

    private RestTestClient.ResponseSpec accept(String accessToken) {
        return accept(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec accept(String accessToken, Long eventPublicId) {
        return restTestClient.post()
                .uri(acceptPath(eventPublicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String acceptPath(Long eventPublicId) {
        return userInvitationPath(eventPublicId) + "/accept";
    }
}
