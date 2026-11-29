package com.tgle.planner.helpers;

import com.tgle.planner.core.errorhandling.ErrorCode;
import org.springframework.test.web.servlet.client.RestTestClient;

public final class UserTestAssertions {

    private UserTestAssertions() {}

    public static void expectProfileNotViewable(RestTestClient.ResponseSpec responseSpec) {
        ErrorTestAssertions.expectErrorResponse(
                responseSpec.expectStatus().isNotFound(),
                ErrorCode.RESOURCE_NOT_FOUND,
                "User could not be found"
        );
    }
}
