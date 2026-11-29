package com.tgle.planner.helpers;

import com.tgle.planner.core.errorhandling.ErrorCode;
import org.springframework.test.web.servlet.client.RestTestClient;

public final class EventTestAssertions {

    private EventTestAssertions() {}

    public static void expectEventForbidden(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectErrorResponse(
                responseSpec.expectStatus().isForbidden(),
                ErrorCode.ACCESS_DENIED,
                "Invalid organizer cannot access this resource"
        );
    }

    public static void expectEventNotFound(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectErrorResponse(
                responseSpec.expectStatus().isNotFound(),
                ErrorCode.RESOURCE_NOT_FOUND,
                "Event could not be found"
        );
    }
}
