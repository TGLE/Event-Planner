package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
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

public class ParticipantLeaveControllerTest extends BaseParticipantControllerTest {

    @Autowired
    private TicketTypeJpaRepository ticketTypeJpaRepository;

    @Autowired
    private TicketJpaRepository ticketJpaRepository;

    private TicketTypeEntity ticketType;
    private TicketEntity ticket;

    @Nested
    class FreeEventTests {

        @BeforeEach
        void setUpFreeEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        }

        @Test
        void shouldReturnNoContentWhenLeavingEvent() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

            leaveEvent()
                    .expectStatus().isNoContent();

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(savedTicket -> {
                        assertThat(savedTicket.getPricePaid()).isNull();
                        assertThat(savedTicket.getCurrency()).isNull();
                        assertThat(savedTicket.getPaymentReference()).isNull();
                        assertThat(savedTicket.getCheckedInAt()).isNull();
                        assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.VOID);
                    });
        }

        @Test
        void shouldReturnCreatedWhenLeavingAndJoiningEvent() {
            UserEntity newUser = userJpaRepository.save(UserTestFactory.createPrivateUser(
                    3L, "John", "Smith"));
            participantJpaRepository.saveAll(List.of(
                    ParticipantTestFactory.createJoined(event, user),
                    ParticipantTestFactory.createJoined(event, newUser)
            ));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token_1"));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, newUser, null, "token_2"));

            leaveEvent()
                    .expectStatus().isNoContent();

            assertOnlyParticipant(event, newUser, ParticipantStatus.JOINED);

            restTestClient.post()
                    .uri(participantPath(event.getPublicId()))
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .exchange()
                    .expectStatus().isCreated();

            assertThat(participantJpaRepository.findAll()).hasSize(2);
            assertThat(ticketJpaRepository.findAll()).hasSize(3);
        }

        @Test
        void shouldReturnConflictWhenLeavingEventWithCheckedInTicket() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(
                    event, user, null, "token", TestClock.DEFAULT_NOW));

            ErrorTestAssertions.expectConflict(leaveEvent(),
                    "You have already checked in and can no longer leave this event");
            assertOnlyParticipant(event, user, ParticipantStatus.JOINED);
            assertThat(ticketJpaRepository.findById(ticket.getId()))
                    .hasValueSatisfying(savedTicket -> {
                        assertThat(savedTicket.getStatus()).isEqualTo(ticket.getStatus());
                        assertThat(savedTicket.getCheckedInAt()).isEqualTo(ticket.getCheckedInAt());
                    });
        }
    }

    @Nested
    class TicketedEventTests {

        @BeforeEach
        void setUpTicketedEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
        }

        @Test
        void shouldReturnNoContentWhenLeavingEvent() {
            UserEntity newUser = userJpaRepository.save(UserTestFactory.createPrivateUser(
                    3L, "John", "Smith"));
            participantJpaRepository.saveAll(List.of(
                    participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user)),
                    participantJpaRepository.save(ParticipantTestFactory.createJoined(event, newUser))
            ));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, ticketType, "token_1"));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, newUser, ticketType, "token_2"));

            leaveEvent()
                    .expectStatus().isNoContent();

            assertOnlyParticipant(event, newUser, ParticipantStatus.JOINED);
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(savedTicket -> {
                        assertThat(savedTicket.getPricePaid()).isEqualTo(ticket.getPricePaid());
                        assertThat(savedTicket.getCurrency()).isEqualTo(ticket.getCurrency());
                        assertThat(savedTicket.getPaymentReference()).isEqualTo(ticket.getPaymentReference());
                        assertThat(savedTicket.getCheckedInAt()).isEqualTo(ticket.getCheckedInAt());
                        assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.VOID);
                    });
        }

        @Test
        void shouldReturnCreatedWhenLeavingAndRejoiningSameEvent() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .capacity(1).build());
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, ticketType, "token"));

            leaveEvent()
                    .expectStatus().isNoContent();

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
    }

    @Nested
    class EventIsCancelledTests {

        @BeforeEach
        void setUpCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
        }

        @Test
        void shouldReturnNoContentWhenLeavingEvent() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

            leaveEvent()
                    .expectStatus().isNoContent();

            assertNoParticipantCreated();

            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(savedTicket -> assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.VOID));
        }

        @Test
        void shouldReturnConflictWhenLeavingEventWithCheckedInTicket() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(
                    event, user, null, "token", TestClock.DEFAULT_NOW));

            ErrorTestAssertions.expectConflict(leaveEvent(),
                    "You have already checked in and can no longer leave this event");
            assertOnlyParticipant(event, user, ParticipantStatus.JOINED);
            assertThat(ticketJpaRepository.findById(ticket.getId()))
                    .hasValueSatisfying(savedTicket -> {
                        assertThat(savedTicket.getStatus()).isEqualTo(ticket.getStatus());
                        assertThat(savedTicket.getCheckedInAt()).isEqualTo(ticket.getCheckedInAt());
                    });
        }
    }

    @Nested
    class UserCannotLeaveTests {

        @BeforeEach
        void setUpPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        }

        @Test
        void shouldReturnNotFoundWhenLeavingPublishedPublicEventAsNonParticipant() {
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token", TestClock.DEFAULT_NOW));
            ParticipantTestAssertions.expectParticipantNotFound(leaveEvent());

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(savedTicket ->
                            assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.VOID));
        }

        @Test
        void shouldReturnNotFoundWhenLeavingPublishedPublicEventAsRemovedParticipant() {
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token", TestClock.DEFAULT_NOW));

            ParticipantTestAssertions.expectParticipantNotFound(leaveEvent());

            assertParticipantStatus(event, user, ParticipantStatus.REMOVED);
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(savedTicket ->
                            assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.VOID));
        }

        @Test
        void shouldReturnNotFoundWhenLeavingPublishedPublicEventAsOrganizer() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, organizer));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token", TestClock.DEFAULT_NOW));

            ParticipantTestAssertions.expectParticipantNotFound(leaveEvent());

            assertParticipantStatus(event, organizer, ParticipantStatus.JOINED);
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(savedTicket ->
                            assertThat(savedTicket.getStatus()).isEqualTo(TicketStatus.ACTIVE));
        }
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnNotFoundWhenLeavingDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, user, ticketType, "token"));

            EventTestAssertions.expectEventNotFound(leaveEvent());

            assertParticipantStatus(event, user, ParticipantStatus.JOINED);
        }

        @Test
        void shouldReturnNotFoundWhenLeavingDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, user, ticketType, "token"));

            EventTestAssertions.expectEventNotFound(leaveEvent());

            assertParticipantStatus(event, user, ParticipantStatus.JOINED);
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            EventTestAssertions.expectEventNotFound(leaveEvent(accessToken, 999999L));
        }
    }

    private TicketPurchaseRequestBuilder ticketPurchaseRequest() {
        return TicketPurchaseRequestBuilder.aTicketPurchaseRequest()
                .forTicketType(ticketType);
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
