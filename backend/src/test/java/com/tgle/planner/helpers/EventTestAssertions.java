package com.tgle.planner.helpers;

import org.springframework.test.web.servlet.client.RestTestClient;

public final class EventTestAssertions {

    private static final String FORBIDDEN_MESSAGE = "Invalid organizer cannot access this resource";
    private static final String NOT_FOUND_MESSAGE = "Event could not be found";

    private EventTestAssertions() {}

    public static void expectEventForbidden(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectForbidden(responseSpec, FORBIDDEN_MESSAGE);
    }

    public static void expectEventNotFound(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectNotFound(responseSpec, NOT_FOUND_MESSAGE);
    }
}
