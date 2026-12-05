package com.tgle.planner.helpers;

import org.springframework.test.web.servlet.client.RestTestClient;

public final class ParticipantTestAssertions {

    private final static String NOT_FOUND_MESSAGE = "Participant could not be found";

    private ParticipantTestAssertions() {}

    public static void expectParticipantNotFound(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectNotFound(responseSpec, NOT_FOUND_MESSAGE);
    }
}
