package com.tgle.planner.ticket.integrationtest;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.ticket.baseintegration.BaseTicketTypeControllerTest;
import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.ticket.presentation.dto.request.TicketTypeCreateRequest;
import com.tgle.planner.ticket.presentation.dto.response.TicketTypeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

public class TicketTypeCreateControllerTest extends BaseTicketTypeControllerTest {

    @Test
    void shouldReturnOkWhenRequestIsValid() {
        event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());

        var request = createTicketTypeCreateRequest();

        var response = createTicketType(request)
                .expectStatus().isOk()
                .expectBody(TicketTypeResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();
        assertThat(response.publicId()).isNotNull();
        assertThat(response.name()).isEqualTo(request.name());
        assertThat(response.description()).isEqualTo(request.description());
        assertThat(response.price()).isEqualTo(request.price());
        assertThat(response.currency()).isEqualTo(request.currency().toUpperCase(Locale.ROOT));
        assertThat(response.capacity()).isNull();
        assertThat(response.remaining()).isNull();
        assertThat(response.status()).isEqualTo(TicketTypeStatus.ACTIVE);

        assertThat(ticketTypeJpaRepository.findByPublicIdAndEventId(response.publicId(), event.getId()))
                .hasValueSatisfying(ticketType -> {
                    assertThat(ticketType.getId()).isNotNull();
                    assertThat(ticketType.getPublicId()).isEqualTo(response.publicId());
                    assertThat(ticketType.getEvent().getId()).isEqualTo(event.getId());
                    assertThat(ticketType.getName()).isEqualTo(response.name());
                    assertThat(ticketType.getDescription()).isEqualTo(response.description());
                    assertThat(ticketType.getPrice()).isEqualTo(response.price());
                    assertThat(ticketType.getCurrency()).isEqualTo(response.currency());
                    assertThat(ticketType.getCapacity()).isNull();
                    assertThat(ticketType.getStatus()).isEqualTo(TicketTypeStatus.ACTIVE);
                });
    }

    @Test
    void shouldReturnOkWhenCreatingTicketTypeForPublishedPublicEvent() {
        event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());

        var request = createTicketTypeCreateRequest();

        createTicketType(request)
                .expectStatus().isOk();
    }

    @Nested
    class RequestIsInvalidTests {

        @BeforeEach
        void setUpTicketRequiredEvent() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
        }

        @Test
        void shouldReturnBadRequestWhenNameIsBlank() {
            var request = new TicketTypeCreateRequest(
                    "",
                    "This is a test ticket",
                    0L,
                    "usd",
                    null
            );

            createTicketType(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsEntry("name", "Name is required");
                    });
        }

        @Test
        void shouldReturnConflictWhenNameAlreadyExists() {
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            var request = new TicketTypeCreateRequest(
                    "Test ticket",
                    "This is a test ticket",
                    0L,
                    "usd",
                    null
            );

            createTicketType(request)
                    .expectStatus().isEqualTo(409)
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.RESOURCE_ALREADY_EXISTS.getCode());
                        assertThat(response.details()).contains("Ticket type already exists with name");
                    });
        }

        @Test
        void shouldReturnConflictWhenNameAlreadyExistsForArchived() {
            ticketTypeJpaRepository.save(TicketTypeTestFactory.createArchived(1L, event));

            var request = new TicketTypeCreateRequest(
                    "Test ticket",
                    "This is a test ticket",
                    0L,
                    "usd",
                    null
            );

            createTicketType(request)
                    .expectStatus().isEqualTo(409);
        }

        @Test
        void shouldReturnBadRequestWhenPriceIsNegative() {
            var request = new TicketTypeCreateRequest(
                    "Test ticket",
                    "This is a test ticket",
                    -1L,
                    "usd",
                    null
            );

            createTicketType(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsEntry(
                                "price", "must be greater than or equal to 0");
                    });
        }

        @Test
        void shouldReturnBadRequestWhenCurrencyIsInvalid() {
            var request = new TicketTypeCreateRequest(
                    "Test ticket",
                    "This is a test ticket",
                    0L,
                    "XXXX",
                    null
            );

            createTicketType(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsEntry(
                                "currency", "Currency must be a valid ISO 4217 code");
                    });
        }

        @Test
        void shouldReturnBadRequestWhenCapacityIsZero() {
            var request = new TicketTypeCreateRequest(
                    "Test ticket",
                    "This is a test ticket",
                    0L,
                    "usd",
                    0
            );

            createTicketType(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsEntry(
                                "capacity", "Capacity must be greater than 0");
                    });
        }
    }

    @Nested
    class EventIsInvalidStateTests {

        @Test
        void shouldReturnConflictForFreeEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));

            ErrorTestAssertions.expectConflict(createTicketType(createTicketTypeCreateRequest()),
                    "Ticket types are only available for events that require tickets");
        }

        @Test
        void shouldReturnConflictForCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.cancelledBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());

            ErrorTestAssertions.expectConflict(createTicketType(createTicketTypeCreateRequest()),
                    "Cannot change ticket types of an event that is cancelled");
        }

        @Test
        void shouldReturnConflictForFinishedEvent() {
            event = eventJpaRepository.save(EventTestFactory.finishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());

            ErrorTestAssertions.expectConflict(createTicketType(createTicketTypeCreateRequest()),
                    "Cannot change ticket types of an event that is finished");
        }

        @Test
        void shouldReturnConflictForDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.deletedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());

            ErrorTestAssertions.expectConflict(createTicketType(createTicketTypeCreateRequest()),
                    "The event is deleted");
        }
    }

    @Nested
    class UserIsNotOrganizerTests {

        @BeforeEach
        void setUpOtherUser() {
            accessToken = accessTokenFor(2L);
        }

        @Test
        void shouldReturnNotFoundForDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());

            ErrorTestAssertions.expectNotFound(createTicketType(createTicketTypeCreateRequest()), "Event");
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());

            ErrorTestAssertions.expectNotFound(createTicketType(createTicketTypeCreateRequest()), "Event");
        }

        @Test
        void shouldReturnForbiddenForPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());

            EventTestAssertions.expectEventForbidden(createTicketType(createTicketTypeCreateRequest()));
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            ErrorTestAssertions.expectNotFound(createTicketType(
                        createTicketTypeCreateRequest(), accessToken, 999999L), "Event");
        }
    }

    private static TicketTypeCreateRequest createTicketTypeCreateRequest() {
        return new TicketTypeCreateRequest(
                "Test Ticket",
                "This is a test ticket",
                0L,
                "usd",
                null
        );
    }

    private RestTestClient.ResponseSpec createTicketType(Object body) {
        return createTicketType(body, accessToken);
    }

    private RestTestClient.ResponseSpec createTicketType(Object body, String accessToken) {
        return createTicketType(body, accessToken, event.getPublicId());
    }

    private RestTestClient.ResponseSpec createTicketType(Object body, String accessToken, Long eventPublicId) {
        return restTestClient.post()
                .uri(ticketTypePath(eventPublicId))
                .headers(httpHeaders -> {
                    httpHeaders.setBearerAuth(accessToken);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                })
                .body(body)
                .exchange();
    }
}
