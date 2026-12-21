package com.tgle.planner.invitation.integrationtest;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.event.domain.enums.EventEntryType;
import com.tgle.planner.event.factory.EventTestFactory;
import com.tgle.planner.event.infrastructure.persistence.entity.EventEntity;
import com.tgle.planner.helpers.ErrorTestAssertions;
import com.tgle.planner.helpers.EventTestAssertions;
import com.tgle.planner.helpers.InvitationTestAssertions;
import com.tgle.planner.helpers.TicketTypeTestAssertions;
import com.tgle.planner.invitation.baseintegration.BaseUserInvitationControllerTest;
import com.tgle.planner.invitation.domain.enums.InvitationStatus;
import com.tgle.planner.invitation.factory.InvitationTestFactory;
import com.tgle.planner.invitation.presentation.dto.response.InvitationResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class InvitationAcceptControllerTest extends BaseUserInvitationControllerTest {

    @Autowired
    private TicketTypeJpaRepository ticketTypeJpaRepository;

    @Autowired
    private TicketJpaRepository ticketJpaRepository;

    private TicketTypeEntity ticketType;

    @Nested
    class WhenEventIsFree {

        @BeforeEach
        void setUpFreeEventAndInvite() {
            event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
        }

        @Test
        void shouldReturnOkWhenAcceptingPendingInvite() {
            acceptInvitation()
                    .expectStatus().isOk()
                    .expectBody(InvitationResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.eventPublicId()).isEqualTo(user.getPublicId());
                        assertThat(response.status()).isEqualTo(InvitationStatus.ACCEPTED);
                    });

            assertThat(invitationJpaRepository.findAll())
                    .singleElement()
                    .satisfies(invitation -> {
                        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
                        assertThat(invitation.getRespondedAt()).isNotNull();
                    });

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
        void shouldReturnBadRequestWhenAcceptingPendingInviteWithTicketType() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            acceptInvitation(ticketPurchaseRequest().build())
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).isEqualTo("Free events don't take a ticket type or payment");
                    });

            assertThat(participantJpaRepository.findAll()).isEmpty();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }
    }

    @Nested
    class WhenEventIsTicketed {

        @BeforeEach
        void setUpTicketedEventAndInvite() {
            event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));
        }

        @Test
        void shouldReturnOkWhenAcceptingPendingInvite() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            acceptInvitation(ticketPurchaseRequest().build())
                    .expectStatus().isOk()
                    .expectBody(InvitationResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.eventPublicId()).isEqualTo(user.getPublicId());
                        assertThat(response.status()).isEqualTo(InvitationStatus.ACCEPTED);
                    });

            assertThat(invitationJpaRepository.findAll())
                    .singleElement()
                    .satisfies(invitation -> {
                        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
                        assertThat(invitation.getRespondedAt()).isNotNull();
                    });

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
        void shouldReturnOkWhenAcceptingInviteWithZeroPriceTicket() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .price(0L).build());

            acceptInvitation(ticketPurchaseRequest().withCardNumber("4000 0000 0000 0002").build())
                    .expectStatus().isOk();
        }

        @Test
        void shouldReturnBadRequestWhenBodyIsMissing() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            acceptInvitation()
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).isEqualTo("Ticket type is required");
                    });

            assertThat(participantJpaRepository.findAll()).isEmpty();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnBadRequestWhenTicketTypeIsMissing() {
            acceptInvitation(ticketPurchaseRequest().withTicketTypePublicId(null).build())
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).isEqualTo("Ticket type is required");
                    });

            assertThat(participantJpaRepository.findAll()).isEmpty();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnBadRequestWhenTicketTypeIsInvalid() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .price(-1L).build());

            acceptInvitation(ticketPurchaseRequest().build())
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.details()).isEqualTo("Price must be zero or positive");
                    });

            assertThat(participantJpaRepository.findAll()).isEmpty();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnBadRequestWhenPaymentDetailsIsInvalid() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            acceptInvitation(ticketPurchaseRequest().withCardNumber("4111-1111-1111-1111-1111").build())
                    .expectStatus().isBadRequest()
                    .expectBody(ErrorResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                        assertThat(response.validationErrors()).containsEntry("payment.cardNumber",
                                "Card number must be 13 to 19 digits");
                    });

            assertThat(participantJpaRepository.findAll()).isEmpty();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnNotFoundWhenTicketTypeIsFromAnotherEvent() {
            EventEntity newEvent = eventJpaRepository.save(EventTestFactory.publishedPublicBuilder(2L, organizer)
                    .entryType(EventEntryType.TICKET_REQUIRED).build());
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, newEvent));

            TicketTypeTestAssertions.expectTicketTypeNotFound(acceptInvitation(ticketPurchaseRequest().build()));

            assertThat(participantJpaRepository.findAll()).isEmpty();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnConflictWhenTicketTypeIsArchived() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createArchived(1L, event));

            ErrorTestAssertions.expectConflict(acceptInvitation(ticketPurchaseRequest().build()),
                    "This ticket type is not available");

            assertThat(participantJpaRepository.findAll()).isEmpty();
            assertThat(ticketJpaRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnConflictWhenTicketTypeIsSoldOut() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.defaultBuilder(1L, event)
                    .capacity(1).build());
            TicketEntity ticket = ticketJpaRepository.save(TicketTestFactory.createActive(
                    event, user, ticketType, "token"));

            ErrorTestAssertions.expectConflict(acceptInvitation(ticketPurchaseRequest().build()),
                    "This ticket type is sold out");

            assertThat(participantJpaRepository.findAll()).isEmpty();
            assertThat(ticketJpaRepository.findAll())
                    .extracting(TicketEntity::getId)
                    .containsExactly(ticket.getId());
        }

        @Test
        void shouldReturnPaymentRequiredWhenCardIsDeclined() {
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            acceptInvitation(ticketPurchaseRequest().withCardNumber("4000 0000 0000 0002").build())
                    .expectStatus().isEqualTo(HttpStatus.PAYMENT_REQUIRED);

            assertThat(invitationJpaRepository.findAll())
                    .singleElement()
                    .satisfies(invitation -> assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING));
        }

        @Test
        void shouldReturnOkWhenAcceptingInviteAsRemovedParticipant() {
            participantJpaRepository.save(ParticipantTestFactory.createRemoved(event, user));
            ticketType = ticketTypeJpaRepository.save(TicketTypeTestFactory.createDefault(1L, event));

            acceptInvitation(ticketPurchaseRequest().build())
                    .expectStatus().isOk()
                    .expectBody(InvitationResponse.class)
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.eventPublicId()).isEqualTo(user.getPublicId());
                        assertThat(response.status()).isEqualTo(InvitationStatus.ACCEPTED);
                    });

            assertThat(participantJpaRepository.findByEventIdAndUserId(event.getId(), user.getId()))
                    .hasValueSatisfying((participant ->
                            assertThat(participant.getStatus()).isEqualTo(ParticipantStatus.JOINED)));
        }
    }

    @Test
    void shouldReturnNotFoundWhenNoInvitation() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));

        InvitationTestAssertions.expectInvitationNotFound(acceptInvitation());
    }

    @Test
    void shouldReturnNotFoundWhenEventIsDeleted() {
        event = eventJpaRepository.save(EventTestFactory.createDeletedPublishedPublic(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        EventTestAssertions.expectEventNotFound(acceptInvitation());
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist() {
        EventTestAssertions.expectEventNotFound(acceptInvitation(999999L, null));
    }

    @Test
    void shouldReturnConflictWhenUserAlreadyAccepted() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createAccepted(event, user));

        ErrorTestAssertions.expectConflict(acceptInvitation(), "Invitation has already been accepted");
    }

    @Test
    void shouldReturnConflictWhenUserAlreadyDeclined() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createDeclined(event, user));

        ErrorTestAssertions.expectConflict(acceptInvitation(), "Invitation has already been declined");
    }

    @Test
    void shouldReturnConflictWhenInvitationIsExpired() {
        event = eventJpaRepository.save(EventTestFactory.createPublishedPrivate(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createExpired(event, user));

        ErrorTestAssertions.expectConflict(acceptInvitation(), "Invitation has expired");
    }

    @Test
    void shouldReturnConflictWhenEventIsCancelled() {
        event = eventJpaRepository.save(EventTestFactory.createCancelled(1L, organizer));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        ErrorTestAssertions.expectConflict(acceptInvitation(), "Only published events can be joined");
    }

    @Test
    void shouldReturnConflictWhenEventCapacityIsFull() {
        event = eventJpaRepository.save(EventTestFactory.publishedBuilder(1L, organizer)
                .capacity(1)
                .build());
        UserEntity participant = userJpaRepository.save(UserTestFactory.createPrivateUser(
                3L, "John", "Snow"));
        participantJpaRepository.save(ParticipantTestFactory.createJoined(event, participant));
        invitationJpaRepository.save(InvitationTestFactory.createPending(event, user));

        ErrorTestAssertions.expectConflict(acceptInvitation(), "The event is full");
    }

    private TicketPurchaseRequestBuilder ticketPurchaseRequest() {
        return TicketPurchaseRequestBuilder.aTicketPurchaseRequest()
                .forTicketType(ticketType);
    }

    private RestTestClient.ResponseSpec acceptInvitation() {
        return acceptInvitation(event.getPublicId(), null);
    }

    private RestTestClient.ResponseSpec acceptInvitation(Object body) {
        return acceptInvitation(event.getPublicId(), body);
    }

    private RestTestClient.ResponseSpec acceptInvitation(Long eventPublicId, Object body) {
        return acceptInvitation(accessToken, eventPublicId, body);
    }

    private RestTestClient.ResponseSpec acceptInvitation(String accessToken, Long eventPublicId, Object body) {
        RestTestClient.RequestBodySpec spec = restTestClient.post()
                .uri(acceptPath(eventPublicId))
                .headers(headers -> headers.setBearerAuth(accessToken));

        if (body != null) {
            spec.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return spec.exchange();
    }

    private String acceptPath(Long eventPublicId) {
        return userInvitationPath(eventPublicId) + "/accept";
    }
}
