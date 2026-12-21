package com.tgle.planner.ticket.presentation.mapper;

import com.tgle.planner.payment.PaymentDetails;
import com.tgle.planner.ticket.application.dto.result.TicketResult;
import com.tgle.planner.ticket.domain.TicketPurchase;
import com.tgle.planner.ticket.domain.model.Ticket;
import com.tgle.planner.ticket.domain.model.TicketType;
import com.tgle.planner.ticket.presentation.dto.request.PaymentDetailsRequest;
import com.tgle.planner.ticket.presentation.dto.request.TicketPurchaseRequest;
import com.tgle.planner.ticket.presentation.dto.response.TicketResponse;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TicketMapper {

    TicketPurchase toPurchase(TicketPurchaseRequest request);
    PaymentDetails toPaymentDetails(PaymentDetailsRequest request);
    TicketResponse toResponse(TicketResult result);

    default TicketPurchase toTicketPurchase(@Nullable TicketPurchaseRequest request) {
        if (request == null) {
            return TicketPurchase.none();
        }
        return toPurchase(request);
    }

    default TicketResult toResult(Ticket ticket, @Nullable TicketType ticketType) {
        if (ticketType == null) {
            return new TicketResult(
                    ticket.getCheckInToken(),
                    null, null, null, null,
                    ticket.getCheckedInAt());
        }
        return new TicketResult(
                ticket.getCheckInToken(),
                ticketType.getPublicId(),
                ticketType.getName(),
                ticket.getPricePaid(),
                ticket.getCurrency(),
                ticket.getCheckedInAt()
        );
    }
}
