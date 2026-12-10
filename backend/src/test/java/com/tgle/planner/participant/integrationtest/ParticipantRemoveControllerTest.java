package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.ParticipantTestAssertions;
import com.tgle.planner.participant.baseintegration.BaseParticipantControllerTest;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class ParticipantRemoveControllerTest extends BaseParticipantControllerTest {

    private UserEntity participant;

    @Nested
    class WithParticipant {

        @BeforeEach
        void setUpParticipant() {
            participant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                    3L, "John", "Smith"));
        }

        @Test
        void shouldReturnNoContentWhenRemovingParticipantAsOrganizer() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
            accessToken = accessTokenFor(organizer);

            removeParticipant()
                    .expectStatus().isNoContent();

            assertParticipantStatus(event, participant, ParticipantStatus.REMOVED);
        }

        @Test
        void shouldReturnForbiddenWhenRemovingParticipantAsNonOrganizer() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));

            EventTestAssertions.expectEventForbidden(removeParticipant());
            assertOnlyParticipant(event, participant, ParticipantStatus.JOINED);
        }

        @Nested
        class WhenUserIsNonParticipant {

            @Test
            void shouldReturnNotFoundForDraftEvent() {
                event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));

                EventTestAssertions.expectEventNotFound(removeParticipant());
                assertOnlyParticipant(event, participant, ParticipantStatus.JOINED);
            }

            @Test
            void shouldReturnNotFoundForDeletedEvent() {
                event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));

                EventTestAssertions.expectEventNotFound(removeParticipant());
                assertOnlyParticipant(event, participant, ParticipantStatus.JOINED);
            }

            @Test
            void shouldReturnNotFoundForPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));

                EventTestAssertions.expectEventNotFound(removeParticipant());
                assertOnlyParticipant(event, participant, ParticipantStatus.JOINED);
            }

            @Test
            void shouldReturnNotFoundWhenEventDoesNotExist() {
                EventTestAssertions.expectEventNotFound(removeParticipant(accessToken, 999999L, user.getPublicId()));
                assertNoParticipantCreated();
            }
        }

        @Test
        void shouldReturnForbiddenWhenRemovingParticipantAsParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.saveAll(List.of(
                    participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant)),
                    participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user))
            ));

            EventTestAssertions.expectEventForbidden(removeParticipant());

            assertThat(participantJpaRepository.findAll())
                    .satisfiesExactlyInAnyOrder(
                            p -> {
                                assertThat(p.getUser().getId()).isEqualTo(participant.getId());
                                assertThat(p.getEvent().getId()).isEqualTo(event.getId());
                                assertThat(p.getStatus()).isEqualTo(ParticipantStatus.JOINED);
                            },
                            participant -> {
                                assertThat(participant.getUser().getId()).isEqualTo(user.getId());
                                assertThat(participant.getEvent().getId()).isEqualTo(event.getId());
                                assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.JOINED);
                            });
        }
    }

    @Nested
    class WhenParticipantDoesNotExist {

        @BeforeEach
        void setUpEventAndAccessToken() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            accessToken = accessTokenFor(organizer);
        }

        @Test
        void shouldReturnNotFoundForUnknownUserPublicId() {
            ParticipantTestAssertions.expectParticipantNotFound(removeParticipant(999999L));
        }

        @Test
        void shouldReturnNotFoundForNonParticipant() {
            ParticipantTestAssertions.expectParticipantNotFound(removeParticipant(user.getPublicId()));
        }

        @Test
        void shouldReturnNotFoundForRemovedParticipant() {
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
            ParticipantTestAssertions.expectParticipantNotFound(removeParticipant(user.getPublicId()));
            assertParticipantStatus(event, user, ParticipantStatus.REMOVED);
        }

        @Test
        void shouldReturnNotFoundForOrganizer() {
            ParticipantTestAssertions.expectParticipantNotFound(removeParticipant(organizer.getPublicId()));
        }
    }

    @Test
    void shouldReturnForbiddenWhenRemovingUnknownParticipantAsNonOrganizer() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        EventTestAssertions.expectEventForbidden(removeParticipant(999999L));
    }

    private RestTestClient.ResponseSpec removeParticipant() {
        return removeParticipant(accessToken, participant.getPublicId());
    }

    private RestTestClient.ResponseSpec removeParticipant(Long userPublicId) {
        return removeParticipant(accessToken, userPublicId);
    }

    private RestTestClient.ResponseSpec removeParticipant(String accessToken, Long userPublicId) {
        return removeParticipant(accessToken, event.getPublicId(), userPublicId);
    }

    private RestTestClient.ResponseSpec removeParticipant(String accessToken, Long eventPublicId, Long userPublicId) {
        return restTestClient.delete()
                .uri(participantPath(eventPublicId) + "/" + userPublicId)
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
