package com.tgle.planner.participant.integrationtest;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.TicketTypeTestAssertions;
import com.tgle.planner.participant.baseintegration.BaseParticipantControllerTest;
import com.tgle.planner.participant.domain.enums.ParticipantStatus;
import com.tgle.planner.participant.factory.ParticipantTestFactory;
import com.tgle.planner.participant.presentation.dto.response.ParticipantResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

public class ParticipantJoinControllerTest extends BaseParticipantControllerTest {

    @Autowired
    private TicketTypeJpaRepository ticketTypeJpaRepository;

    @Autowired
    private TicketJpaRepository ticketJpaRepository;

    private TicketTypeEntity ticketType;

    @Test
    void shouldReturnCreatedWhenJoiningFreePublishedPublicEvent() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));

        joinEvent()
                .expectStatus().isCreated()
                .expectBody(ParticipantResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.eventPublicId()).isEqualTo(event.getPublicId());
                    assertThat(response.status()).isEqualTo(ParticipantStatus.JOINED);
                });

        assertParticipantStatus(event, user, ParticipantStatus.JOINED);
        assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                .hasValueSatisfying(ticket -> {
                    assertThat(ticket.getPricePaid()).isNull();
                    assertThat(ticket.getCurrency()).isNull();
                    assertThat(ticket.getPaymentReference()).isNull();
                    assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ACTIVE);
                    assertThat(ticket.getCheckInToken()).isNotNull();
                    assertThat(ticket.getCheckedInAt()).isNull();
                });
    }

    @Test
    void shouldReturnBadRequestWhenJoiningFreeEventWithTicketType() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPublic(1L, organizer));
        ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

        joinEvent(ticketPurchaseRequest().build())
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.details()).isEqualTo("Free events don't take a ticket type or payment");
                });

        assertNoParticipantCreated();
        assertThat(ticketJpaRepository.findAll()).isEmpty();
    }

    @Nested
    class WhenEventIsTicketed {

        @BeforeEach
        void setUpTicketedEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
        }

        @Test
        void shouldReturnCreatedWhenJoiningTicketedPublishedPublicEvent() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            joinEvent(ticketPurchaseRequest().build())
                    .expectStatus().isCreated()
                    .expectBody(ParticipantResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.eventPublicId()).isEqualTo(event.getPublicId());
                        assertThat(response.status()).isEqualTo(ParticipantStatus.JOINED);
                    });

            assertParticipantStatus(event, user, ParticipantStatus.JOINED);
            assertThat(ticketJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying(ticket -> {
                        assertThat(ticket.getPricePaid()).isEqualTo(ticketType.getPrice());
                        assertThat(ticket.getCurrency()).isEqualTo(ticketType.getCurrency());
                        assertThat(ticket.getPaymentReference()).isNotNull();
                        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ACTIVE);
                        assertThat(ticket.getCheckInToken()).isNotNull();
                        assertThat(ticket.getCheckedInAt()).isNull();
                    });
        }

        @Test
        void shouldReturnCreatedWhenJoiningTicketedEventWithZeroPriceTicket() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .price(0L).build());

            joinEvent(ticketPurchaseRequest().withCardNumber("4000 0000 0000 0002").build())
                    .expectStatus().isCreated();
        }

        @Test
        void shouldReturnBadRequestWhenBodyIsMissing() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            joinEvent()
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).isEqualTo("Ticket type is required");
                    });

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnBadRequestWhenTicketTypeIsMissing() {
            joinEvent(ticketPurchaseRequest().withTicketTypePublicId(null).build())
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).isEqualTo("Ticket type is required");
                    });

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnBadRequestWhenTicketTypeIsInvalid() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .price(-1L).build());

            joinEvent(ticketPurchaseRequest().build())
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).isEqualTo("Price must be zero or positive");
                    });

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnBadRequestWhenPaymentDetailsIsInvalid() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            joinEvent(ticketPurchaseRequest().withCardNumber("4111-1111-1111-1111-1111").build())
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsEntry("payment.cardNumber",
                                "Card number must be 13 to 19 digits");
                    });

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnNotFoundWhenTicketTypeIsFromAnotherEvent() {
            EventEntity newEvent = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(2L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, newEvent));

            TicketTypeTestAssertions.expectTicketTypeNotFound(joinEvent(ticketPurchaseRequest().build()));

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnConflictWhenTicketTypeIsArchived() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createArchived(1L, event));

            ErrorTestAssertions.expectConflict(joinEvent(ticketPurchaseRequest().build()),
                    "This ticket type is not available");

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnConflictWhenTicketTypeIsSoldOut() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .capacity(1).build());
            TicketEntity ticket = ticketJpaRepository.save(TicketTestFactory.createActive(
                    event, user, ticketType, "token"));

            ErrorTestAssertions.expectConflict(joinEvent(ticketPurchaseRequest().build()),
                    "This ticket type is sold out");

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll())
                    .extracting(TicketEntity::getId)
                    .containsExactly(ticket.getId());
        }

        @Test
        void shouldReturnPaymentRequiredWhenCardIsDeclined() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            joinEvent(ticketPurchaseRequest().withCardNumber("4000 0000 0000 0002").build())
                    .expectStatus().isEqualTo(HttpStatus.PAYMENT_REQUIRED);
        }
    }

    @Nested
    class WhenUserCannotJoin {

        @BeforeEach
        void setUpTicketedEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
        }

        @Test
        void shouldReturnConflictWhenParticipantAlreadyJoined() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            ErrorTestAssertions.expectConflict(joinEvent(ticketPurchaseRequest().build()),
                    "You have already joined this event");

            assertOnlyParticipant(event, user, ParticipantStatus.JOINED);
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnConflictWhenOrganizerJoinsOwnEvent() {
            accessToken = accessTokenFor(organizer);

            ErrorTestAssertions.expectConflict(joinEvent(ticketPurchaseRequest().build()),
                    "The organizer cannot create their own event");

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnForbiddenWhenJoiningAsRemovedParticipant() {
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));

            ErrorTestAssertions.expectForbidden(joinEvent(ticketPurchaseRequest().build()),
                    "You can no longer join this event");

            assertOnlyParticipant(event, user, ParticipantStatus.REMOVED);
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnNotFoundWhenJoiningDraftPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDraftPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(joinEvent());

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnNotFoundWhenJoiningDeletedPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDeletedPublishedPublic(1L, organizer));

            EventTestAssertions.expectEventNotFound(joinEvent());

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnNotFoundWhenJoiningPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            EventTestAssertions.expectEventNotFound(joinEvent(ticketPurchaseRequest().build()));

            assertNoParticipantCreated();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            EventTestAssertions.expectEventNotFound(joinEvent(999999L, null));

            assertNoParticipantCreated();
        }

        @Test
        void shouldReturnConflictWhenJoiningCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.createCancelledPublic(1L, organizer));

            ErrorTestAssertions.expectConflict(joinEvent(), "Only published events can be joined");

            assertNoParticipantCreated();
        }
    }

    @Nested
    class WhenEventHasCapacityLimit {

        @BeforeEach
        void setUpCapacityEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .capacity(1).build());
        }

        @Test
        void shouldReturnCreatedWhenJoiningEventWithOneSpotLeft() {
            joinEvent()
                    .expectStatus().isCreated()
                    .expectBody(ParticipantResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.status()).isEqualTo(ParticipantStatus.JOINED);
                    });

            assertParticipantStatus(event, user, ParticipantStatus.JOINED);
        }

        @Test
        void shouldReturnConflictWhenJoiningFullEvent() {
            UserEntity joinedUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, joinedUser));

            ErrorTestAssertions.expectConflict(joinEvent(), "The event is full");

            assertThat(participantJpaRepository.findAll()).hasSize(1);
        }

        @Test
        void shouldReturnCreatedWhenJoiningEventWithRemovedParticipant() {
            UserEntity joinedUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, joinedUser));

            joinEvent()
                    .expectStatus().isCreated()
                    .expectBody(ParticipantResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.status()).isEqualTo(ParticipantStatus.JOINED);
                    });

            assertThat(participantJpaRepository.findAll())
                    .satisfiesExactlyInAnyOrder(
                            participant -> {
                                assertThat(participant.getUser().getId()).isEqualTo(joinedUser.getId());
                                assertThat(participant.getEvent().getId()).isEqualTo(event.getId());
                                assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.REMOVED);
                            },
                            participant -> {
                                assertThat(participant.getUser().getId()).isEqualTo(user.getId());
                                assertThat(participant.getEvent().getId()).isEqualTo(event.getId());
                                assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.JOINED);
                            });
        }

        @Test
        void shouldReturnConflictWhenParticipantAlreadyJoinedFullEvent() {
            participantJpaRepository.save(ParticipantTestFactory.createJoined(event, user));

            ErrorTestAssertions.expectConflict(joinEvent(), "You have already joined this event");

            assertOnlyParticipant(event, user, ParticipantStatus.JOINED);
        }

        @Test
        void shouldReturnCreatedAndConflictWhenJoiningConcurrently() {
            UserEntity secondUser = userJpaRepository.save(UserTestFactory.createPrivateUser(3L, "John", "Smith"));
            String otherAccessToken = accessTokenFor(secondUser);
            CountDownLatch start = new CountDownLatch(1);

            try (var executor = Executors.newFixedThreadPool(2)) {
                var firstRequest = CompletableFuture.supplyAsync(() -> joinEvent(accessToken, start), executor);
                var secondRequest = CompletableFuture.supplyAsync(() -> joinEvent(otherAccessToken, start), executor);

                start.countDown();

                HttpStatusCode firstStatus = firstRequest.join();
                HttpStatusCode secondStatus = secondRequest.join();

                assertThat(List.of(firstStatus, secondStatus))
                        .containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);

                UserEntity joinedParticipant = (firstStatus == HttpStatus.CREATED) ? user : secondUser;

                assertOnlyParticipant(event, joinedParticipant, ParticipantStatus.JOINED);
            }
        }
    }

    private TicketPurchaseRequestBuilder ticketPurchaseRequest() {
        return TicketPurchaseRequestBuilder.aTicketPurchaseRequest()
                .forTicketType(ticketType);
    }

    private HttpStatusCode joinEvent(String accessToken, CountDownLatch start) {
        try {
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out for start latch");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        return joinEvent(accessToken, event.getPublicId(), null)
                .returnResult(Void.class)
                .getStatus();
    }

    private RestTestClient.ResponseSpec joinEvent() {
        return joinEvent(event.getPublicId(), null);
    }

    private RestTestClient.ResponseSpec joinEvent(Object body) {
        return joinEvent(event.getPublicId(), body);
    }

    private RestTestClient.ResponseSpec joinEvent(Long eventPublicId, Object body) {
        return joinEvent(accessToken, eventPublicId, body);
    }

    private RestTestClient.ResponseSpec joinEvent(String accessToken, Long eventPublicId, Object body) {
        RestTestClient.RequestBodySpec spec = restTestClient.post()
                .uri(participantPath(eventPublicId))
                .headers(headers -> headers.setBearerAuth(accessToken));

        if (body != null) {
            spec.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return spec.exchange();
    }
}
