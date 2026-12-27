package com.tgle.planner.helpers;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public final class ErrorTestAssertions {

    private ErrorTestAssertions() {}

    public static void expectForbidden(RestTestClient.ResponseSpec responseSpec, String expectedDetailMessage) {
        expectErrorResponse(
                responseSpec.expectStatus().isForbidden(),
                ErrorCode.ACCESS_DENIED,
                expectedDetailMessage
        );
    }

    public static void expectNotFound(RestTestClient.ResponseSpec responseSpec, String entityName) {
        expectErrorResponse(
                responseSpec.expectStatus().isNotFound(),
                ErrorCode.RESOURCE_NOT_FOUND,
                entityName + " could not be found"
        );
    }

    public static void expectConflict(RestTestClient.ResponseSpec responseSpec, String expectedDetailMessage) {
        expectErrorResponse(
                responseSpec.expectStatus().isEqualTo(409),
                ErrorCode.DATA_CONFLICT,
                expectedDetailMessage
        );
    }

    public static void expectErrorResponse(
            RestTestClient.ResponseSpec responseSpec,
            ErrorCode expectedErrorCode,
            String expectedDetailMessage
    ) {
        responseSpec
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(expectedErrorCode.getCode());
                    assertThat(response.details()).contains(expectedDetailMessage);
                });
    }
}
