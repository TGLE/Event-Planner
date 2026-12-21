package com.tgle.planner.payment.builder;

import com.tgle.planner.ticket.infrastructure.persistence.entity.TicketTypeEntity;
import com.tgle.planner.ticket.presentation.dto.request.PaymentDetailsRequest;
import com.tgle.planner.ticket.presentation.dto.request.TicketPurchaseRequest;

public final class TicketPurchaseRequestBuilder {

    private Long ticketTypePublicId = 1L;
    private String cardNumber = "4111 1111 1111 1111";
    private int expiryMonth = 12;
    private int expiryYear = 2030;
    private String cvv = "123";
    private String cardholderName = "John Doe";
    private boolean includePayment = true;

    private TicketPurchaseRequestBuilder() {}

    public static TicketPurchaseRequestBuilder aTicketPurchaseRequest() {
        return new TicketPurchaseRequestBuilder();
    }

    public static TicketPurchaseRequestBuilder aTicketPurchaseRequest(TicketTypeEntity ticketType) {
        return new TicketPurchaseRequestBuilder();
    }

    public TicketPurchaseRequestBuilder forTicketType(TicketTypeEntity ticketType) {
        this.ticketTypePublicId = ticketType != null ? ticketType.getPublicId() : null;
        return this;
    }

    public TicketPurchaseRequestBuilder withTicketTypePublicId(Long ticketTypePublicId) {
        this.ticketTypePublicId = ticketTypePublicId;
        return this;
    }

    public TicketPurchaseRequestBuilder withCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
        return this;
    }

    public TicketPurchaseRequestBuilder withExpiry(int expiryMonth, int expiryYear) {
        this.expiryMonth = expiryMonth;
        this.expiryYear = expiryYear;
        return this;
    }

    public TicketPurchaseRequestBuilder withCvv(String cvv) {
        this.cvv = cvv;
        return this;
    }

    public TicketPurchaseRequestBuilder withCardholderName(String cardholderName) {
        this.cardholderName = cardholderName;
        return this;
    }

    public TicketPurchaseRequestBuilder withoutPayment() {
        this.includePayment = false;
        return this;
    }

    public TicketPurchaseRequest build() {
        PaymentDetailsRequest payment = includePayment
                ? new PaymentDetailsRequest(cardNumber, expiryMonth, expiryYear, cvv, cardholderName)
                : null;
        return new TicketPurchaseRequest(ticketTypePublicId, payment);
    }
}
