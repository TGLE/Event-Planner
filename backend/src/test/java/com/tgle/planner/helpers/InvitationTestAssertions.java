package com.tgle.planner.helpers;

import org.springframework.test.web.servlet.client.RestTestClient;

public final class InvitationTestAssertions {

    private static final String NOT_FOUND_MESSAGE = "Invitation could not be found";

    private InvitationTestAssertions() {}

    public static void expectInvitationNotFound(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectNotFound(responseSpec, NOT_FOUND_MESSAGE);
    }
}
