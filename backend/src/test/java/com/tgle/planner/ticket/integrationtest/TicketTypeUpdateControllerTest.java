package com.tgle.planner.ticket.integrationtest;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.TicketTypeTestAssertions;
import com.tgle.planner.ticket.baseintegration.BaseTicketTypeControllerTest;
import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import com.tgle.planner.ticket.factory.TicketTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.ticket.presentation.dto.request.TicketTypeUpdateRequest;
import com.tgle.planner.ticket.presentation.dto.response.TicketTypeResponse;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.openapitools.jackson.nullable.JsonNullable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TicketTypeUpdateControllerTest extends BaseTicketTypeControllerTest {

    @Nested
    class WhenEventRequiresTicket {

        @BeforeEach
        void setUpActiveTicketType() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
        }

        @Test
        void shouldReturnOkWhenRequestIsValid() {
            String updatedName = "Updated ticket";
            String updatedDescription = "Updated description";
            Integer updatedCapacity = 2;
            TicketTypeStatus updatedStatus = TicketTypeStatus.ARCHIVED;

            var request = new TicketTypeUpdateRequest(
                    updatedName,
                    JsonNullable.of(updatedDescription),
                    null,
                    null,
                    JsonNullable.of(updatedCapacity),
                    updatedStatus
            );

            updateTicketType(request)
                    .expectStatus().isOk()
                    .expectBody(TicketTypeResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.publicId()).isEqualTo(ticketType.getPublicId());
                        assertThat(response.name()).isEqualTo(updatedName);
                        assertThat(response.description()).isEqualTo(updatedDescription);
                        assertThat(response.price()).isEqualTo(ticketType.getPrice());
                        assertThat(response.currency()).isEqualTo(ticketType.getCurrency());
                        assertThat(response.capacity()).isEqualTo(updatedCapacity);
                        assertThat(response.remaining()).isEqualTo(updatedCapacity);
                        assertThat(response.status()).isEqualTo(updatedStatus);
                    });

            assertThat(ticketTypeJpaRepository.findByPublicIdAndEventId(ticketType.getPublicId(), event.getId()))
                    .hasValueSatisfying(ticketType -> {
                        assertThat(ticketType.getId()).isNotNull();
                        assertThat(ticketType.getPublicId()).isEqualTo(1L);
                        assertThat(ticketType.getEvent().getId()).isEqualTo(event.getId());
                        assertThat(ticketType.getName()).isEqualTo(updatedName);
                        assertThat(ticketType.getDescription()).isEqualTo(updatedDescription);
                        assertThat(ticketType.getPrice()).isEqualTo(100L);
                        assertThat(ticketType.getCurrency()).isEqualTo("USD");
                        assertThat(ticketType.getCapacity()).isEqualTo(updatedCapacity);
                        assertThat(ticketType.getStatus()).isEqualTo(TicketTypeStatus.ARCHIVED);
                    });
        }

        @Test
        void shouldReturnOkWhenClearingDescriptionAndCapacity() {
            var request = new TicketTypeUpdateRequest(
                    null, JsonNullable.of(null), null, null, JsonNullable.of(null), null);

            updateTicketType(request)
                    .expectStatus().isOk()
                    .expectBody(TicketTypeResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.description()).isNull();
                        assertThat(response.capacity()).isNull();
                    });

            assertThat(ticketTypeJpaRepository.findByPublicIdAndEventId(ticketType.getPublicId(), event.getId()))
                    .hasValueSatisfying(ticketType -> {
                        assertThat(ticketType.getDescription()).isNull();
                        assertThat(ticketType.getCapacity()).isNull();
                    });
        }

        @Test
        void shouldReturnOkWhenArchivingAndRestoringTicketType() {
            var archiveRequest = new TicketTypeUpdateRequest(
                    null, JsonNullable.undefined(), null, null, JsonNullable.undefined(), TicketTypeStatus.ARCHIVED);

            updateTicketType(archiveRequest)
                    .expectStatus().isOk();

            assertThat(ticketTypeJpaRepository.findByPublicIdAndEventId(ticketType.getPublicId(), event.getId()))
                    .hasValueSatisfying(ticketType ->
                            assertThat(ticketType.getStatus()).isEqualTo(TicketTypeStatus.ARCHIVED));

            var restoreRequest = new TicketTypeUpdateRequest(
                    null, JsonNullable.undefined(), null, null, JsonNullable.undefined(), TicketTypeStatus.ACTIVE);

            updateTicketType(restoreRequest)
                    .expectStatus().isOk();

            assertThat(ticketTypeJpaRepository.findByPublicIdAndEventId(ticketType.getPublicId(), event.getId()))
                    .hasValueSatisfying(ticketType ->
                            assertThat(ticketType.getStatus()).isEqualTo(TicketTypeStatus.ACTIVE));
        }

        @Test
        void shouldReturnBadRequestWhenFieldsAreInvalid() {
            var request = new TicketTypeUpdateRequest(
                    "",
                    JsonNullable.undefined(),
                    -1L,
                    "US",
                    JsonNullable.undefined(),
                    null
            );

            updateTicketType(request)
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsOnlyKeys("name", "price", "currency");
                    });
        }

        @Test
        void shouldReturnConflictWhenUpdatingNameAlreadyExists() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(2L, event)
                    .name("Updated ticket").build());

            var request = new TicketTypeUpdateRequest(
                    "Test ticket",
                    JsonNullable.undefined(),
                    null,
                    null,
                    JsonNullable.undefined(),
                    null
            );

            updateTicketType(request)
                    .expectStatus().isEqualTo(409)
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.RESOURCE_ALREADY_EXISTS.getCode());
                        assertThat(response.details()).contains("Ticket type already exists with name");
                    });
        }
    }

    @Test
    void shouldReturnConflictWhenUpdatingPriceWithOnlyVoidedTicket() {
        event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
        ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, ticketType, "token"));

        var request = new TicketTypeUpdateRequest(
                null,
                JsonNullable.undefined(),
                200L,
                null,
                JsonNullable.undefined(),
                null
        );

        ErrorTestAssertions.expectConflict(updateTicketType(request),
                "Price cannot be changed once tickets have been issued");
    }

    @Nested
    class WhenTicketIsActive {

        @BeforeEach
        void setUpActiveTicket() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
            user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, user, ticketType, "token"));
        }

        @Test
        void shouldReturnOkWhenUpdatingNameAndDescriptionAndSamePrice() {
            String updatedName = "Updated name";
            String updatedDescription = "Updated description";
            Long samePrice = 100L;

            var request = new TicketTypeUpdateRequest(
                    updatedName,
                    JsonNullable.of(updatedDescription),
                    samePrice,
                    null,
                    JsonNullable.undefined(),
                    null
            );

            updateTicketType(request)
                    .expectStatus().isOk();

            assertThat(ticketTypeJpaRepository.findByPublicIdAndEventId(ticketType.getPublicId(), event.getId()))
                    .hasValueSatisfying(ticketType -> {
                        assertThat(ticketType.getName()).isEqualTo(updatedName);
                        assertThat(ticketType.getDescription()).isEqualTo(updatedDescription);
                        assertThat(ticketType.getPrice()).isEqualTo(samePrice);
                    });
        }

        @Test
        void shouldReturnConflictWhenUpdatingPriceAndCurrency() {
            var request = new TicketTypeUpdateRequest(
                    null,
                    JsonNullable.undefined(),
                    200L,
                    "EUR",
                    JsonNullable.undefined(),
                    null
            );

            updateTicketType(request)
                    .expectStatus().isEqualTo(409)
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.DATA_CONFLICT.getCode());
                        assertThat(response.details())
                                .contains("Price cannot be changed once tickets have been issued")
                                .contains("Currency cannot be changed once tickets have been issued");
                    });
        }
    }

    @Nested
    class WhenUpdatingCapacity {

        @BeforeEach
        void setUpTicketTypeWithCapacity() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .capacity(3)
                    .build());
            ticketJpaRepository.saveAll(List.of(
                    TicketTestFactory.createActive(event, user, ticketType, "token_1"),
                    TicketTestFactory.createActive(event, user, ticketType, "token_2")
            ));
        }

        @Test
        void shouldReturnOkWhenCapacityIsEqualToSoldCount() {
            updateTicketType(createTicketTypeUpdateRequestCapacity(2))
                    .expectStatus().isOk();

            assertThat(ticketTypeJpaRepository.findByPublicIdAndEventId(ticketType.getPublicId(), event.getId()))
                    .hasValueSatisfying(ticketType -> assertThat(ticketType.getCapacity()).isEqualTo(2));
        }

        @Test
        void shouldReturnOkWhenUpdatingCapacityWithVoidedTicket() {
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, ticketType, "token"));

            updateTicketType(createTicketTypeUpdateRequestCapacity(2))
                    .expectStatus().isOk();

            assertThat(ticketTypeJpaRepository.findByPublicIdAndEventId(ticketType.getPublicId(), event.getId()))
                    .hasValueSatisfying(ticketType -> assertThat(ticketType.getCapacity()).isEqualTo(2));
        }

        @Test
        void shouldReturnBadRequestWhenCapacityIsBelowSoldCount() {
            updateTicketType(createTicketTypeUpdateRequestCapacity(1))
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).contains("cannot be lower than the number of tickets sold");
                    });
        }

        private static TicketTypeUpdateRequest createTicketTypeUpdateRequestCapacity(Integer capacity) {
            return new TicketTypeUpdateRequest(
                    null,
                    JsonNullable.undefined(),
                    null,
                    null,
                    JsonNullable.of(capacity),
                    null);
        }
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnConflictForFreeEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(updateTicketType(createTicketTypeUpdateRequest()),
                    "Ticket types are only available for events that require tickets");
        }

        @Test
        void shouldReturnConflictForCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.cancelledBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(updateTicketType(createTicketTypeUpdateRequest()),
                    "Cannot change ticket types of an event that is cancelled");
        }

        @Test
        void shouldReturnConflictForFinishedEvent() {
            event = eventJpaRepository.save(EventTestFactory.finishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(updateTicketType(createTicketTypeUpdateRequest()),
                    "Cannot change ticket types of an event that is finished");
        }

        @Test
        void shouldReturnConflictForDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.deletedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(updateTicketType(createTicketTypeUpdateRequest()),
                    "The event is deleted");
        }
    }

    @Nested
    class WhenUserIsNotOrganizer {

        @BeforeEach
        void setUpOtherUser() {
            accessToken = accessTokenFor(2L);
        }

        @Test
        void shouldReturnNotFoundForDraftEvent() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            EventTestAssertions.expectEventNotFound(updateTicketType(createTicketTypeUpdateRequest()));
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            EventTestAssertions.expectEventNotFound(updateTicketType(createTicketTypeUpdateRequest()));
        }

        @Test
        void shouldReturnForbiddenForPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            EventTestAssertions.expectEventForbidden(updateTicketType(createTicketTypeUpdateRequest()));
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());

            EventTestAssertions.expectEventNotFound(updateTicketType(
                    createTicketTypeUpdateRequest(), accessToken, event.getPublicId(), 999999L));
        }
    }

    @Test
    void shouldReturnNotFoundWhenTicketTypeIsFromAnotherEvent() {
        event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        EventEntity anotherEvent = eventJpaRepository.save(EventTestFactory.defaultBuilder(2L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, anotherEvent));

        TicketTypeTestAssertions.expectTicketTypeNotFound(updateTicketType(createTicketTypeUpdateRequest()));
    }

    @Test
    void shouldReturnNotFoundWhenTicketTypeIsUnknown() {
        event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());

        TicketTypeTestAssertions.expectTicketTypeNotFound(updateTicketType(
                createTicketTypeUpdateRequest(), accessToken, event.getPublicId(), 999999L));
    }

    private static TicketTypeUpdateRequest createTicketTypeUpdateRequest() {
        return new TicketTypeUpdateRequest(
                "Updated name",
                JsonNullable.undefined(),
                null,
                null,
                JsonNullable.undefined(),
                null
        );
    }

    private RestTestClient.ResponseSpec updateTicketType(Object body) {
        return updateTicketType(body, accessToken, event.getPublicId(), ticketType.getPublicId());
    }

    private RestTestClient.ResponseSpec updateTicketType(
            Object body, String accessToken, Long eventPublicId, Long ticketTypePublicId
    ) {
        return restTestClient.patch()
                .uri(updateTicketTypePath(eventPublicId, ticketTypePublicId))
                .headers(httpHeaders -> {
                    httpHeaders.setBearerAuth(accessToken);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                })
                .body(body)
                .exchange();
    }

    private String updateTicketTypePath(Long eventPublicId, Long ticketTypePublicId) {
        return ticketTypePath(eventPublicId) + "/" + ticketTypePublicId;
    }
}
