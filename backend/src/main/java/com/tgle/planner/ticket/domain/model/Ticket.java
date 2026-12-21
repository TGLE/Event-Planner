package com.tgle.planner.ticket.domain.model;

import com.tgle.planner.core.errorhandling.exception.ConflictException;
import com.tgle.planner.ticket.domain.TicketValidator;
import com.tgle.planner.ticket.domain.data.TicketCreateData;
import com.tgle.planner.ticket.domain.enums.TicketStatus;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.Instant;
import java.util.Locale;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Ticket {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long eventId;
    private final Long userId;
    private final Long ticketTypeId;
    private final Long pricePaid;
    private final String currency;
    private final String paymentReference;
    private final TicketStatus status;
    private final String checkInToken;
    private final Instant checkedInAt;

    @Builder(toBuilder = true)
    private Ticket(Long id, Long eventId, Long userId, Long ticketTypeId, Long pricePaid, String currency,
                   String paymentReference, TicketStatus status, String checkInToken, Instant checkedInAt
    ) {
        TicketValidator.validateEventId(eventId);
        TicketValidator.validateUserId(userId);
        TicketValidator.validateCheckInToken(checkInToken);
        TicketValidator.validatePayment(ticketTypeId, pricePaid, currency, paymentReference);

        this.id = id;
        this.eventId = eventId;
        this.userId = userId;
        this.ticketTypeId = ticketTypeId;
        this.pricePaid = pricePaid;
        this.currency = currency != null ? currency.toUpperCase(Locale.ROOT) : null;
        this.paymentReference = paymentReference;
        this.status = status != null ? status : TicketStatus.ACTIVE;
        this.checkInToken = checkInToken;
        this.checkedInAt = checkedInAt;
    }

    public static Ticket create(TicketCreateData data, Long eventId, Long userId, String checkInToken) {
        return Ticket.builder()
                .eventId(eventId)
                .userId(userId)
                .ticketTypeId(data.ticketTypeId())
                .pricePaid(data.pricePaid())
                .currency(data.currency())
                .paymentReference(data.paymentReference())
                .checkInToken(checkInToken)
                .build();
    }

    public Ticket voidTicket() {
        ensureActive();

        return toBuilder()
                .status(TicketStatus.VOID)
                .build();
    }

    public Ticket checkIn(Instant now) {
        ensureActive();
        ensureNotCheckedIn();

        return toBuilder()
                .checkedInAt(now)
                .build();
    }

    public void ensureCanLeave() {
        if (isCheckedIn()) {
            throw new ConflictException("You have already checked in and can no longer leave this event");
        }
    }

    public void ensureActive() {
        if (!isActive()) {
            throw new ConflictException("Ticket is no longer active");
        }
    }

    private void ensureNotCheckedIn() {
        if (isCheckedIn()) {
            throw new ConflictException("Ticket has already been checked in");
        }
    }

    public boolean isCheckedIn() {
        return checkedInAt != null;
    }

    public boolean isActive() {
        return status == TicketStatus.ACTIVE;
    }

    public boolean isVoid() {
        return status == TicketStatus.VOID;
    }
}
