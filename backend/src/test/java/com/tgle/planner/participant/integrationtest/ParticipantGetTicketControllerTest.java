package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.TicketTestAssertions;
import com.tgle.planner.participant.baseintegration.BaseParticipantControllerTest;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.ticket.factory.TicketTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketJpaRepository;
import com.tgle.planner.ticket.infrastructure.persistence.repository.TicketTypeJpaRepository;
import com.tgle.planner.ticket.presentation.dto.response.TicketResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class ParticipantGetTicketControllerTest extends BaseParticipantControllerTest {

    @Autowired
    private TicketTypeJpaRepository ticketTypeJpaRepository;

    @Autowired
    private TicketJpaRepository ticketJpaRepository;

    private TicketTypeEntity ticketType;

    @Test
    void shouldReturnOkForPublishedPrivateFreeEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

        getParticipantTicket()
                .expectStatus().isOk()
                .expectHeader().cacheControl(CacheControl.noStore())
                .expectBody(TicketResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.checkInToken()).isNotBlank();
                    assertThat(response.ticketTypePublicId()).isNull();
                    assertThat(response.ticketTypeName()).isNull();
                    assertThat(response.pricePaid()).isNull();
                    assertThat(response.currency()).isNull();
                    assertThat(response.checkedInAt()).isNull();
                });
    }

    @Test
    void shouldReturnOkForPublishedPrivateTicketedEvent() {
        event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
        ticketJpaRepository.save(TicketTestFactory.createActive(event, user, ticketType, "token"));

        getParticipantTicket()
                .expectStatus().isOk()
                .expectHeader().cacheControl(CacheControl.noStore())
                .expectBody(TicketResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.checkInToken()).isNotBlank();
                    assertThat(response.ticketTypePublicId()).isEqualTo(ticketType.getPublicId());
                    assertThat(response.ticketTypeName()).isEqualTo(ticketType.getName());
                    assertThat(response.pricePaid()).isEqualTo(ticketType.getPrice());
                    assertThat(response.currency()).isEqualTo(ticketType.getCurrency());
                    assertThat(response.checkedInAt()).isNull();
                });
    }

    @Test
    void shouldReturnOkForCancelledEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

        getParticipantTicket()
                .expectStatus().isOk();
    }

    @Test
    void shouldReturnNotFoundWhenUserIsOrganizerOnPublishedPublicEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));
        accessToken = accessTokenFor(organizer);

        TicketTestAssertions.expectTicketNotFound(getParticipantTicket());
    }

    @Test
    void shouldReturnNotFoundWhenUserIsVisitorOnPublishedPublicEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));
        UserEntity visitor = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
        accessToken = accessTokenFor(visitor);

        TicketTestAssertions.expectTicketNotFound(getParticipantTicket());
    }

    @Test
    void shouldReturnNotFoundWhenUserIsRemovedParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
        ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token"));

        TicketTestAssertions.expectTicketNotFound(getParticipantTicket());
    }

    @Test
    void shouldReturnNotFoundWhenUserHasVoidedTicket() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token"));

        TicketTestAssertions.expectTicketNotFound(getParticipantTicket());
    }

    @Nested
    class EventIsInvalidStateTests {

        @Test
        void shouldReturnNotFoundForDraft() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token"));
            EventTestAssertions.expectEventNotFound(getParticipantTicket());
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivate() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token"));
            EventTestAssertions.expectEventNotFound(getParticipantTicket());
        }

        @Test
        void shouldReturnNotFoundForDeleted() {
            event = eventJpaRepository.save(EventTestFactory.createDeleted(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token"));
            EventTestAssertions.expectEventNotFound(getParticipantTicket());
        }

        @Test
        void shouldReturnNotFoundForMissing() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token"));
            EventTestAssertions.expectEventNotFound(getParticipantTicket(accessToken, 999999L));
        }
    }

    private RestTestClient.ResponseSpec getParticipantTicket() {
        return getParticipantTicket(accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec getParticipantTicket(String accessToken, Long eventPublicId) {
        return restTestClient.get()
                .uri(getParticipantTicketPath(eventPublicId))
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }

    private String getParticipantTicketPath(Long eventPublicId) {
        return participantPath(eventPublicId) + "/me/ticket";
    }
}
