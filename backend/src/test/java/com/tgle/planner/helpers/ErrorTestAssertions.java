package com.tgle.planner.helpers;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public final class ErrorTestAssertions {

    private ErrorTestAssertions() {}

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
