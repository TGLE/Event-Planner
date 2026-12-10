package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.ParticipantTestAssertions;
import com.tgle.planner.participant.baseintegration.BaseParticipantControllerTest;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class ParticipantLeaveControllerTest extends BaseParticipantControllerTest {

    @Test
    void shouldReturnNoContentWhenLeavingPublishedPublicEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

        leaveEvent()
                .expectStatus().isNoContent();

        assertNoParticipantCreated();
    }

    @Test
    void shouldReturnNoContentWhenLeavingCancelledPrivateEvent() {
        event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

        leaveEvent()
                .expectStatus().isNoContent();

        assertNoParticipantCreated();
    }

    @Test
    void shouldReturnCreatedWhenLeavingAndJoiningPublishedPublicEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        UserEntity secondUser = userJpaRepository.save(UserTestFactory.createPrivateUser(
                3L, "John", "Smith"));
        participantJpaRepository.saveAll(List.of(
                ParticipantTestFactory.createJoined(event, user),
                ParticipantTestFactory.createJoined(event, secondUser)
        ));

        leaveEvent()
                .expectStatus().isNoContent();

        assertThat(participantJpaRepository.findAll()).hasSize(1);

        restTestClient.post()
                .uri(participantPath(event.getPublicId()))
                .headers(headers -> headers.setBearerAuth(accessToken))
                .exchange()
                .expectStatus().isCreated();

        assertThat(participantJpaRepository.findAll()).hasSize(2);
    }

    @Nested
    class WhenUserCannotLeave {

        @Test
        void shouldReturnNotFoundWhenLeavingPublishedPublicEventAsNonParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

            ParticipantTestAssertions.expectParticipantNotFound(leaveEvent());

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnNotFoundWhenLeavingPublishedPublicEventAsRemovedParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));

            ParticipantTestAssertions.expectParticipantNotFound(leaveEvent());

            assertParticipantStatus(event, user, ParticipantStatus.REMOVED);
        }

        @Test
        void shouldReturnNotFoundWhenLeavingPublishedPublicEventAsOrganizer() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, organizer));

            ParticipantTestAssertions.expectParticipantNotFound(leaveEvent());

            assertParticipantStatus(event, organizer, ParticipantStatus.JOINED);
        }
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnNotFoundWhenLeavingDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            EventTestAssertions.expectEventNotFound(leaveEvent());

            assertThat(participantJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(participant ->
                            assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.JOINED));
        }

        @Test
        void shouldReturnNotFoundWhenLeavingDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            EventTestAssertions.expectEventNotFound(leaveEvent());

            assertThat(participantJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(participant ->
                            assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.JOINED));
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            EventTestAssertions.expectEventNotFound(leaveEvent(accessToken, 999999L));
        }
    }

    private RestTestClient.ResponseSpec leaveEvent() {
        return leaveEvent(accessToken);
    }

    private RestTestClient.ResponseSpec leaveEvent(String accessToken) {
        return leaveEvent(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec leaveEvent(String accessToken, Long eventPublicId) {
        return restTestClient.delete()
                .uri(participantPath(eventPublicId) + "/me")
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
