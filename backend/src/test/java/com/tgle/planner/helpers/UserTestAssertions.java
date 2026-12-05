package com.tgle.planner.helpers;

import org.springframework.test.web.servlet.client.RestTestClient;

public final class UserTestAssertions {

    private static final String NOT_FOUND_MESSAGE = "User could not be found";

    private UserTestAssertions() {}

    public static void expectProfileNotFound(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectNotFound(responseSpec, NOT_FOUND_MESSAGE);
    }
}
