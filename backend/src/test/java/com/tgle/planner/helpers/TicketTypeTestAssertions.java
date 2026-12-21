package com.tgle.planner.helpers;

import org.springframework.test.web.servlet.client.RestTestClient;

public final class TicketTypeTestAssertions {

    private static final String NOT_FOUND_MESSAGE = "Ticket type could not be found";

    private TicketTypeTestAssertions() {}

    public static void expectTicketTypeNotFound(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectNotFound(responseSpec, NOT_FOUND_MESSAGE);
    }
}
