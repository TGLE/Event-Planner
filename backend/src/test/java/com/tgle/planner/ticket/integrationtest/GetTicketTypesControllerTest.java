package com.tgle.planner.ticket.integrationtest;

import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.participant.infrastructure.persistence.repository.ParticipantJpaRepository;
import com.tgle.planner.ticket.baseintegration.BaseTicketTypeControllerTest;
import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import com.tgle.planner.ticket.factory.TicketTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.presentation.dto.response.TicketTypeResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

public class GetTicketTypesControllerTest extends BaseTicketTypeControllerTest {

    @Autowired
    private ParticipantJpaRepository participantJpaRepository;

    @Nested
    class EventIsPublishedPublicTests {

        @BeforeEach
        void setUpPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketTypeJpaRepository.saveAll(List.of(
                    TicketTypeTestFactory.createDefault(1L, event),
                    TicketTypeTestFactory.archivedBuilder(2L, event).name("Test ticket_2").build()
            ));
        }

        @Test
        void shouldReturnResultWhenFindingOnlyActiveTicketTypeAsNonOrganizer() {
            getTicketTypes("status", "ARCHIVED")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<List<TicketTypeResponse>>() {})
                    .value(response ->
                            assertThat(response)
                                    .isNotNull()
                                    .extracting(TicketTypeResponse::status)
                                    .containsExactly(TicketTypeStatus.ACTIVE));
        }

        @Test
        void shouldReturnResultWhenFindingTicketTypesAsOrganizer() {
            getTicketTypesAuthenticated()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<List<TicketTypeResponse>>() {})
                    .value(response ->
                            assertThat(response)
                                    .isNotNull()
                                    .extracting(TicketTypeResponse::status)
                                    .containsExactlyInAnyOrder(TicketTypeStatus.ACTIVE, TicketTypeStatus.ARCHIVED));
        }

        @Test
        void shouldReturnResultWhenFilteringByActiveTicketTypeAsOrganizer() {
            getTicketTypesAuthenticated("status", "ACTIVE")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<List<TicketTypeResponse>>() {})
                    .value(response ->
                            assertThat(response)
                                    .isNotNull()
                                    .extracting(TicketTypeResponse::status)
                                    .containsExactly(TicketTypeStatus.ACTIVE));
        }
    }

    @Nested
    class UserIsVisitorTests {

        @Test
        void shouldReturnResultForCancelledPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.cancelledPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            getTicketTypes()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<List<TicketTypeResponse>>() {})
                    .value(response ->
                            assertThat(response)
                                    .isNotNull()
                                    .extracting(TicketTypeResponse::status)
                                    .containsExactly(TicketTypeStatus.ACTIVE));
        }

        @Test
        void shouldReturnResultForFinishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.finishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            getTicketTypes()
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<List<TicketTypeResponse>>() {})
                    .value(response ->
                            assertThat(response)
                                    .isNotNull()
                                    .extracting(TicketTypeResponse::status)
                                    .containsExactly(TicketTypeStatus.ACTIVE));
        }

        @Test
        void shouldReturnNotFoundForDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectNotFound(getTicketTypes(), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectNotFound(getTicketTypes(), "Event");
        }

        @Test
        void shouldReturnNotFoundForDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.deletedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectNotFound(getTicketTypes(), "Event");
        }
    }

    @Test
    void shouldReturnResultWhenFindingOnlyActiveTicketTypesAsParticipant() {
        event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        ticketTypeJpaRepository.saveAll(List.of(
                TicketTypeTestFactory.createDefault(1L, event),
                TicketTypeTestFactory.archivedBuilder(2L, event).name("Test ticket_2").build()
        ));
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        accessToken = accessTokenFor(user);

        getTicketTypesAuthenticated()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<TicketTypeResponse>>() {})
                .value(response ->
                        assertThat(response)
                                .isNotNull()
                                .extracting(TicketTypeResponse::status)
                                .containsExactly(TicketTypeStatus.ACTIVE));
    }

    @Test
    void shouldReturnEmptyResultWhenEventIsFree() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

        getTicketTypes()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<TicketTypeResponse>>() {})
                .value(response ->
                        assertThat(response)
                                .isNotNull()
                                .isEmpty());
    }

    @Test
    void shouldReturnResultWhenFindingTicketTypesCountingOnlyActiveTickets() {
        event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));

        TicketTypeEntity ticketType_1 = TicketTypeTestFactory.defaultBuilder(1L, event)
                .name("Ticket One").capacity(5).build();
        TicketTypeEntity ticketType_2 = TicketTypeTestFactory.defaultBuilder(2L, event)
                .name("Ticket Two").capacity(10).build();
        TicketTypeEntity ticketType_3 = TicketTypeTestFactory.defaultBuilder(3L, event)
                .name("Ticket Three").capacity(15).build();
        ticketTypeJpaRepository.saveAll(List.of(ticketType_1, ticketType_2, ticketType_3));

        ticketJpaRepository.saveAll(List.of(
                TicketTestFactory.createActive(event, user, ticketType_1, "token_1"),
                TicketTestFactory.createActive(event, user, ticketType_1, "token_2"),
                TicketTestFactory.createVoid(event, user, ticketType_1, "token_3"),
                TicketTestFactory.createActive(event, user, ticketType_2, "token_4"),
                TicketTestFactory.createActive(event, user, ticketType_2, "token_5"),
                TicketTestFactory.createActive(event, user, ticketType_2, "token_6")
        ));

        EventEntity otherEvent =
                eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(2L, organizer)
                        .entryType(EventEntryType.TICKET_REQUIRED).build());

        TicketTypeEntity otherTicketType_1 = TicketTypeTestFactory.defaultBuilder(4L, otherEvent)
                .name("Other Ticket One").capacity(5).build();
        TicketTypeEntity otherTicketType_2 = TicketTypeTestFactory.defaultBuilder(5L, otherEvent)
                .name("Other Ticket Two").capacity(10).build();
        TicketTypeEntity otherTicketType_3 = TicketTypeTestFactory.defaultBuilder(6L, otherEvent)
                .name("Other Ticket Three").capacity(15).build();
        ticketTypeJpaRepository.saveAll(List.of(otherTicketType_1, otherTicketType_2, otherTicketType_3));

        ticketJpaRepository.saveAll(List.of(
                TicketTestFactory.createActive(otherEvent, user, otherTicketType_1, "token_7"),
                TicketTestFactory.createActive(otherEvent, user, otherTicketType_1, "token_8"),
                TicketTestFactory.createVoid(otherEvent, user, otherTicketType_1, "token_9"),
                TicketTestFactory.createActive(otherEvent, user, otherTicketType_2, "token_10"),
                TicketTestFactory.createActive(otherEvent, user, otherTicketType_2, "token_11"),
                TicketTestFactory.createActive(otherEvent, user, otherTicketType_2, "token_12")
        ));

        getTicketTypes()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<List<TicketTypeResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response)
                            .isNotNull()
                            .extracting(TicketTypeResponse::name, TicketTypeResponse::remaining)
                            .containsExactlyInAnyOrder(
                                    tuple("Ticket One", 3),
                                    tuple("Ticket Two", 7),
                                    tuple("Ticket Three", 15)
                            );
                });
    }

    private RestTestClient.ResponseSpec getTicketTypes(Object... queryParams) {
        return getTicketTypes(null, event.getPublicId(), queryParams);
    }

    private RestTestClient.ResponseSpec getTicketTypesAuthenticated(Object... queryParams) {
        return getTicketTypes(accessToken, event.getPublicId(), queryParams);
    }

    private RestTestClient.ResponseSpec getTicketTypes(String accessToken, Long eventPublicId, Object... queryParams) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(ticketTypePath(eventPublicId));
                    for (int i = 0; i < queryParams.length; i += 2) {
                        String key = String.valueOf(queryParams[i]);
                        String value = String.valueOf(queryParams[i + 1]);
                        uriBuilder.queryParam(key, value);
                    }
                    return uriBuilder.build();
                })
                .headers(httpHeaders -> {
                    if (accessToken != null) {
                        httpHeaders.setBearerAuth(accessToken);
                    }
                })
                .exchange();
    }
}
