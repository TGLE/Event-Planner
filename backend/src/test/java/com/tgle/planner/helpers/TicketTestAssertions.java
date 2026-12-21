package com.tgle.planner.helpers;

import org.springframework.test.web.servlet.client.RestTestClient;

public class TicketTestAssertions {

    private static final String NOT_FOUND_MESSAGE = "Ticket could not be found";

    private TicketTestAssertions() {}

    public static void expectTicketNotFound(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectNotFound(responseSpec, NOT_FOUND_MESSAGE);
    }
}
