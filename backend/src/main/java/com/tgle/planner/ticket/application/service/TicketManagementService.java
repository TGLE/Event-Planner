package com.tgle.planner.ticket.application.service;

import com.tgle.planner.payment.PaymentDetails;
import com.tgle.planner.payment.PaymentGateway;
import com.tgle.planner.payment.PaymentRequest;
import com.tgle.planner.ticket.application.CheckInTokenGenerator;
import com.tgle.planner.ticket.domain.data.TicketCreateData;
import com.tgle.planner.ticket.domain.model.Ticket;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.domain.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TicketManagementService {

    private final TicketRepository ticketRepository;
    private final CheckInTokenGenerator generator;
    private final PaymentGateway paymentGateway;

    @Transactional
    public Ticket issueFreeTicket(Long eventId, Long userId) {
        return ticketRepository.save(Ticket.create(TicketCreateData.free(), eventId, userId, generator.generate()));
    }

    @Transactional
    public Ticket issuePaidTicket(
            Long eventId, Long userId, TicketType ticketType, long soldCount, PaymentDetails payment
    ) {
        ticketType.ensureCanBeSold(soldCount);
        String reference = charge(ticketType, payment);
        var data = new TicketCreateData(ticketType.getId(), ticketType.getPrice(), ticketType.getCurrency(), reference);
        return ticketRepository.save(Ticket.create(data, eventId, userId, generator.generate()));
    }

    @Transactional
    public Ticket checkIn(Ticket ticket, Instant now) {
        return ticketRepository.save(ticket.checkIn(now));
    }

    @Transactional
    public void voidTicket(Ticket ticket) {
        ticketRepository.save(ticket.voidTicket());
    }

    private @Nullable String charge(TicketType ticketType, PaymentDetails payment) {
        if (ticketType.getPrice() == 0) {
            return null;
        }
        var request = new PaymentRequest(ticketType.getPrice(), ticketType.getCurrency(), payment);
        return paymentGateway.charge(request).reference();
    }
}
