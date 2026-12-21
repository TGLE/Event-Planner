package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.ParticipantTestAssertions;
import com.tgle.planner.participant.baseintegration.BaseParticipantControllerTest;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.payment.builder.TicketPurchaseRequestBuilder;
import com.tgle.planner.ticket.domain.enums.TicketStatus;
import com.tgle.planner.ticket.factory.TicketTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketEntity;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketJpaRepository;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class ParticipantRemoveControllerTest extends BaseParticipantControllerTest {

    @Autowired
    private TicketTypeJpaRepository ticketTypeJpaRepository;

    @Autowired
    private TicketJpaRepository ticketJpaRepository;

    private TicketTypeEntity ticketType;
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
            ticketJpaRepository.save(TicketTestFactory.createActive(
                    event, participant, null, "token", TestClock.DEFAULT_NOW));
            accessToken = accessTokenFor(organizer);

            removeParticipant()
                    .expectStatus().isNoContent();

            assertParticipantStatus(event, participant, ParticipantStatus.REMOVED);
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), participant.getId()))
                    .hasValueSatisfying(savedTicket -> {
                        assertThat(savedTicket.getPricePaid()).isNull();
                        assertThat(savedTicket.getCurrency()).isNull();
                        assertThat(savedTicket.getPaymentReference()).isNull();
                        assertThat(savedTicket.getCheckedInAt()).isEqualTo(TestClock.DEFAULT_NOW);
                        assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.VOID);
                    });
        }

        @Test
        void shouldReturnCreatedWhenRemovingParticipantAndAnotherJoins() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .capacity(1).build());
            ticketJpaRepository.save(TicketTestFactory.createActive(event, participant, ticketType, "token"));
            accessToken = accessTokenFor(organizer);

            removeParticipant()
                    .expectStatus().isNoContent();

            accessToken = accessTokenFor(user);

            restTestClient.post()
                    .uri(participantPath(event.getPublicId()))
                    .headers(httpHeaders -> {
                        httpHeaders.setBearerAuth(accessToken);
                        httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                    })
                    .body(ticketPurchaseRequest().build())
                    .exchange()
                    .expectStatus().isCreated();

            assertThat(ticketJpaRepository.findAll())
                    .extracting(TicketEntity::getStatus)
                    .containsExactlyInAnyOrder(TicketStatus.ACTIVE, TicketStatus.VOID);
        }

        @Test
        void shouldReturnForbiddenWhenRemovingParticipantAsNonOrganizer() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, participant, null, "token"));

            EventTestAssertions.expectEventForbidden(removeParticipant());
            assertOnlyParticipant(event, participant, ParticipantStatus.JOINED);
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), participant.getId()))
                    .hasValueSatisfying(savedTicket ->
                            assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.ACTIVE));
        }

        @Nested
        class WhenUserIsNonParticipant {

            @Test
            void shouldReturnNotFoundForDraftEvent() {
                event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
                ticketJpaRepository.save(TicketTestFactory.createActive(event, participant, null, "token"));

                EventTestAssertions.expectEventNotFound(removeParticipant());
                assertOnlyParticipant(event, participant, ParticipantStatus.JOINED);
                assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), participant.getId()))
                        .hasValueSatisfying(savedTicket ->
                                assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.ACTIVE));
            }

            @Test
            void shouldReturnNotFoundForDeletedEvent() {
                event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
                ticketJpaRepository.save(TicketTestFactory.createActive(event, participant, null, "token"));

                EventTestAssertions.expectEventNotFound(removeParticipant());
                assertOnlyParticipant(event, participant, ParticipantStatus.JOINED);
                assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), participant.getId()))
                        .hasValueSatisfying(savedTicket ->
                                assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.ACTIVE));
            }

            @Test
            void shouldReturnNotFoundForPrivateEvent() {
                event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
                ticketJpaRepository.save(TicketTestFactory.createActive(event, participant, null, "token"));

                EventTestAssertions.expectEventNotFound(removeParticipant());
                assertOnlyParticipant(event, participant, ParticipantStatus.JOINED);
                assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), participant.getId()))
                        .hasValueSatisfying(savedTicket ->
                                assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.ACTIVE));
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
            ticketJpaRepository.saveAll(List.of(
                    ticketJpaRepository.save(TicketTestFactory.createActive(event, participant, null, "token_1")),
                    ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token_2"))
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

            assertThat(ticketJpaRepository.findAll())
                    .isNotEmpty()
                    .extracting(TicketEntity::getStatus)
                    .containsOnly(TicketStatus.ACTIVE);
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
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token"));
            ParticipantTestAssertions.expectParticipantNotFound(removeParticipant(user.getPublicId()));
            assertParticipantStatus(event, user, ParticipantStatus.REMOVED);
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(savedTicket ->
                            assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.VOID));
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

    private TicketPurchaseRequestBuilder ticketPurchaseRequest() {
        return TicketPurchaseRequestBuilder.aTicketPurchaseRequest()
                .forTicketType(ticketType);
    }

    private RestTestClient.ResponseSpec removeParticipant() {
        return removeParticipant(participant.getPublicId());
    }

    private RestTestClient.ResponseSpec removeParticipant(Long userPublicId) {
        return removeParticipant(accessToken, event.getPublicId(), userPublicId);
    }

    private RestTestClient.ResponseSpec removeParticipant(String accessToken, Long eventPublicId, Long userPublicId) {
        return restTestClient.delete()
                .uri(participantPath(eventPublicId) + "/" + userPublicId)
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
