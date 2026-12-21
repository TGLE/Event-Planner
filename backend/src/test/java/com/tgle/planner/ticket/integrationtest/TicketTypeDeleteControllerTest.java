package com.tgle.planner.ticket.integrationtest;

import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.TicketTypeTestAssertions;
import com.tgle.planner.ticket.baseintegration.BaseTicketTypeControllerTest;
import com.tgle.planner.ticket.factory.TicketTestFactory;
import com.tgle.planner.ticket.factory.TicketTypeTestFactory;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class TicketTypeDeleteControllerTest extends BaseTicketTypeControllerTest {

    @Nested
    class WhenEventRequiresTicket {

        @BeforeEach
        void setUpTicketEvent() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED)
                    .build());
        }

        @Test
        void shouldReturnNoContentWhenDeletingActiveTicketType() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            deleteTicketType()
                    .expectStatus().isNoContent();

            assertThat(ticketTypeJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnNoContentWhenDeletingArchivedTicketType() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createArchived(1L, event));

            deleteTicketType()
                    .expectStatus().isNoContent();

            assertThat(ticketTypeJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnConflictWhenDeletingTicketTypeForActiveTicket() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
            user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            ticketJpaRepository.save(TicketTestFactory.createActive(event, user, ticketType, "token"));

            ErrorTestAssertions.expectConflict(deleteTicketType(),
                    "A ticket type with issued tickets cannot be deleted, archive it instead");
        }

        @Test
        void shouldReturnConflictWhenDeletingTicketTypeFromVoidedTicket() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));
            user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
            ticketJpaRepository.save(TicketTestFactory.createVoid(event, user, ticketType, "token"));

            ErrorTestAssertions.expectConflict(deleteTicketType(),
                    "A ticket type with issued tickets cannot be deleted, archive it instead");
        }
    }

    @Nested
    class WhenEventIsInvalidState {

        @Test
        void shouldReturnConflictForFreeEvent() {
            event = eventJpaRepository.save(EventTestFactory.createDefault(1L, organizer));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(deleteTicketType(),
                    "Ticket types are only available for events that require tickets");
        }

        @Test
        void shouldReturnConflictForCancelledEvent() {
            event = eventJpaRepository.save(EventTestFactory.cancelledBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(deleteTicketType(),
                    "Cannot change ticket types of an event that is cancelled");
        }

        @Test
        void shouldReturnConflictForFinishedEvent() {
            event = eventJpaRepository.save(EventTestFactory.finishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(deleteTicketType(),
                    "Cannot change ticket types of an event that is finished");
        }

        @Test
        void shouldReturnConflictForDeletedEvent() {
            event = eventJpaRepository.save(EventTestFactory.deletedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            ErrorTestAssertions.expectConflict(deleteTicketType(),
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

            EventTestAssertions.expectEventNotFound(deleteTicketType());
        }

        @Test
        void shouldReturnNotFoundForPublishedPrivateEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            EventTestAssertions.expectEventNotFound(deleteTicketType());
        }

        @Test
        void shouldReturnForbiddenForPublishedPublicEvent() {
            event = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            EventTestAssertions.expectEventForbidden(deleteTicketType());
        }

        @Test
        void shouldReturnNotFoundWhenEventDoesNotExist() {
            event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());

            EventTestAssertions.expectEventNotFound(deleteTicketType(accessToken, event.getPublicId(), 999999L));
        }
    }

    @Test
    void shouldReturnNotFoundWhenTicketTypeIsFromAnotherEvent() {
        event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        EventEntity anotherEvent = eventJpaRepository.save(EventTestFactory.defaultBuilder(2L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());
        ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, anotherEvent));

        TicketTypeTestAssertions.expectTicketTypeNotFound(deleteTicketType());
    }

    @Test
    void shouldReturnNotFoundWhenTicketTypeIsUnknown() {
        event = eventJpaRepository.save(EventTestFactory.defaultBuilder(1L, organizer)
                .entryType(EventEntryType.TICKET_REQUIRED).build());

        TicketTypeTestAssertions.expectTicketTypeNotFound(deleteTicketType(accessToken, event.getPublicId(), 999999L));
    }

    private RestTestClient.ResponseSpec deleteTicketType() {
        return deleteTicketType(accessToken, event.getPublicId(), ticketType.getPublicId());
    }

    private RestTestClient.ResponseSpec deleteTicketType(
            String accessToken, Long eventPublicId, Long ticketTypePublicId
    ) {
        return restTestClient.delete()
                .uri(deleteTicketTypePath(eventPublicId, ticketTypePublicId))
                .headers(httpHeaders -> {
                    httpHeaders.setBearerAuth(accessToken);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                })
                .exchange();
    }

    private String deleteTicketTypePath(Long eventPublicId, Long ticketTypePublicId) {
        return ticketTypePath(eventPublicId) + "/" + ticketTypePublicId;
    }
}
