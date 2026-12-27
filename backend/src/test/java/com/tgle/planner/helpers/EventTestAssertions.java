package com.tgle.planner.helpers;

import org.springframework.test.web.servlet.client.RestTestClient;

public final class EventTestAssertions {

    private static final String FORBIDDEN_MESSAGE = "Invalid organizer cannot access this resource";

    private EventTestAssertions() {}

    public static void expectEventForbidden(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectForbidden(responseSpec, FORBIDDEN_MESSAGE);
    }
}
