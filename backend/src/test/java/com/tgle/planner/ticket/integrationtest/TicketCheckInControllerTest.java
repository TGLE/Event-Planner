package com.tgle.planner.ticket.integrationtest;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.clock.TestClock;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.TicketTestAssertions;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.participant.infrastructure.persistence.repository.ParticipantJpaRepository;
import com.tgle.planner.ticket.baseintegration.BaseTicketTypeControllerTest;
import com.tgle.planner.ticket.factory.TicketTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketEntity;
import com.tgle.planner.ticket.presentation.dto.request.CheckInRequest;
import com.tgle.planner.ticket.presentation.dto.response.CheckInResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

public class TicketCheckInControllerTest extends BaseTicketTypeControllerTest {

    @Autowired
    private ParticipantJpaRepository participantJpaRepository;

    private TicketEntity ticket;

    @BeforeEach
    void setUpUser() {
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
    }

    @Test
    void shouldReturnOkWhenCheckingInTicketForTicketedEvent() {
        event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, ticketType, "token"));

        checkIn()
                .expectStatus().isOk()
                .expectBody(CheckInResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.checkedInAt()).isEqualTo(TestClock.DEFAULT_NOW);
                    assertThat(response.firstName()).isEqualTo(user.getFirstName());
                    assertThat(response.lastName()).isEqualTo(user.getLastName());
                    assertThat(response.ticketTypeName()).isEqualTo(ticketType.getName());
                });

        assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                .hasValueSatisfying(savedTicket ->
                        assertThat(savedTicket.getCheckedInAt()).isEqualTo(TestClock.DEFAULT_NOW));
    }

    @Test
    void shouldReturnOkWhenCheckingInTicketForFreeEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

        checkIn()
                .expectStatus().isOk()
                .expectBody(CheckInResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.checkedInAt()).isEqualTo(TestClock.DEFAULT_NOW);
                    assertThat(response.firstName()).isEqualTo(user.getFirstName());
                    assertThat(response.lastName()).isEqualTo(user.getLastName());
                    assertThat(response.ticketTypeName()).isNull();
                });

        assertThat(ticketJpaRepository.findById(ticket.getId()))
                .hasValueSatisfying(savedTicket ->
                        assertThat(savedTicket.getCheckedInAt()).isEqualTo(TestClock.DEFAULT_NOW));
    }

    @Test
    void shouldReturnOkWhenCheckingInTicketAtExactOpenWindowBoundary() {
        Duration lead = Duration.ofHours(2);
        event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                .startTime(TestClock.DEFAULT_NOW.plus(lead))
                .endTime(TestClock.DEFAULT_NOW.plus(lead).plus(lead))
                .build());
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

        checkIn()
                .expectStatus().isOk();

        assertThat(ticketJpaRepository.findById(ticket.getId()))
                .hasValueSatisfying(savedTicket ->
                        assertThat(savedTicket.getCheckedInAt()).isEqualTo(TestClock.DEFAULT_NOW));
    }

    @Test
    void shouldReturnConflictWhenCheckingInTicketAtNotOpenedWindow() {
        Duration lead = Duration.ofHours(2);
        event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                .startTime(TestClock.DEFAULT_NOW.plus(lead).plusSeconds(1))
                .endTime(TestClock.DEFAULT_NOW.plus(lead).plus(lead))
                .build());
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

        ErrorTestAssertions.expectConflict(checkIn(), "Check-in has not opened yet");

        assertThat(ticketJpaRepository.findById(ticket.getId()))
                .hasValueSatisfying(savedTicket -> assertThat(savedTicket.getCheckedInAt()).isNull());
    }

    @Test
    void shouldReturnConflictWhenCheckingInTicketAtClosedWindow() {
        event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                .startTime(TestClock.DEFAULT_NOW.minus(Duration.ofHours(2)))
                .endTime(TestClock.DEFAULT_NOW)
                .build());
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

        ErrorTestAssertions.expectConflict(checkIn(), "Check-in has closed");

        assertThat(ticketJpaRepository.findById(ticket.getId()))
                .hasValueSatisfying(savedTicket -> assertThat(savedTicket.getCheckedInAt()).isNull());
    }

    @Test
    void shouldReturnConflictWhenCheckingInTicketAtCancelledEvent() {
        event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

        ErrorTestAssertions.expectConflict(checkIn(), "Check-in is only available for published events");
    }

    @Test
    void shouldReturnConflictWhenTicketIsAlreadyCheckedIn() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

        checkIn()
                .expectStatus().isOk();

        ErrorTestAssertions.expectConflict(checkIn(), "Ticket has already been checked in");

        assertThat(ticketJpaRepository.findById(ticket.getId()))
                .hasValueSatisfying(savedTicket ->
                        assertThat(savedTicket.getCheckedInAt()).isEqualTo(TestClock.DEFAULT_NOW));
    }

    @Test
    void shouldReturnConflictWhenCheckingInVoidedTicket() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, null, "token"));

        ErrorTestAssertions.expectConflict(checkIn(), "Ticket is no longer active");
    }

    @Test
    void shouldReturnNotFoundWhenCheckingInTicketWithUnknownToken() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        TicketTestAssertions.expectTicketNotFound(checkIn(accessToken, event.getPublicId(),
                new CheckInRequest("999999")));
    }

    @Test
    void shouldReturnNotFoundWhenCheckingInTicketFromAnotherEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        EventEntity newEvent = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(2L, organizer));
        participantJpaRepository.saveAll(List.of(
                participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user)),
                participantJpaRepository.save(ParticipantTestFactory.createJoined(newEvent, user))
        ));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(newEvent, user, null, "token"));

        TicketTestAssertions.expectTicketNotFound(checkIn());
    }

    @Test
    void shouldReturnBadRequestWhenCheckingInTicketWithBlankToken() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, ""));

        checkIn()
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).containsEntry("checkInToken", "must not be blank");
                });
    }

    @Test
    void shouldReturnForbiddenWhenCheckingInTicketAsParticipant() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, ""));
    }

    @Nested
    class UserIsNotOrganizerTests {

        @BeforeEach
        void setUpOtherAccessToken() {
            accessToken = accessTokenFor(user);
        }

        @Test
        void shouldReturnForbiddenForParticipant() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

            EventTestAssertions.expectEventForbidden(checkIn());
        }

        @Test
        void shouldReturnNotFoundForDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

            EventTestAssertions.expectEventNotFound(checkIn());
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

            EventTestAssertions.expectEventNotFound(checkIn());
        }

        @Test
        void shouldReturnForbiddenForPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

            EventTestAssertions.expectEventForbidden(checkIn());
        }

        @Test
        void shouldReturnNotFoundForMissingEvent() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));

            EventTestAssertions.expectEventNotFound(checkIn(accessToken, 999999L, new CheckInRequest(
                    ticket.getCheckInToken())));
        }
    }

    @Test
    void shouldReturnOkAndConflictWhenCheckingInSameTicketConcurrently() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        ticket = ticketJpaRepository.save(TicketTestFactory.createActive(event, user, null, "token"));
        CountDownLatch start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var firstRequest = CompletableFuture.supplyAsync(() -> checkIn(start), executor);
            var secondRequest = CompletableFuture.supplyAsync(() -> checkIn(start), executor);

            start.countDown();

            HttpStatusCode firstStatus = firstRequest.join();
            HttpStatusCode secondStatus = secondRequest.join();

            assertThat(List.of(firstStatus, secondStatus))
                    .containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);

            assertThat(ticketJpaRepository.findById(ticket.getId()))
                    .hasValueSatisfying(savedTicket ->
                            assertThat(savedTicket.getCheckedInAt()).isEqualTo(TestClock.DEFAULT_NOW));
        }
    }

    private HttpStatusCode checkIn(CountDownLatch start) {
        try {
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out for start latch");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        return checkIn()
                .returnResult(Void.class)
                .getStatus();
    }

    private RestTestClient.ResponseSpec checkIn() {
        return checkIn(accessToken, event.getPublicId(), new CheckInRequest(ticket.getCheckInToken()));
    }

    private RestTestClient.ResponseSpec checkIn(String accessToken, Long eventPublicId, Object body) {
        return restTestClient.post()
                .uri(checkInPath(eventPublicId))
                .headers(httpHeaders -> {
                    httpHeaders.setBearerAuth(accessToken);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                })
                .body(body)
                .exchange();
    }

    private String checkInPath(Long eventPublicId) {
        return ApiPaths.EVENTS + "/" + eventPublicId + "/check-ins";
    }
}
