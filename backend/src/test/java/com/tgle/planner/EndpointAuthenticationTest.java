package com.tgle.planner;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;

import java.util.stream.Stream;

public class EndpointAuthenticationTest extends BaseIntegrationTest {

    @ParameterizedTest(name = "{0} {1} requires authentication")
    @MethodSource("protectedEndpoints")
    void shouldReturnUnauthorizedWithoutAccessToken(HttpMethod method, String path) {
        restTestClient.method(method)
                .uri(path)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    static Stream<Arguments> protectedEndpoints() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, mainPath("/events")),
                Arguments.of(HttpMethod.PATCH, mainPath("/events/1")),
                Arguments.of(HttpMethod.POST, mainPath("/events/publish")),
                Arguments.of(HttpMethod.POST, mainPath("/events/cancel")),
                Arguments.of(HttpMethod.POST, mainPath("/events/restore")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1")),
                Arguments.of(HttpMethod.GET, mainPath("/events/me")),

                Arguments.of(HttpMethod.POST, mainPath("/events/1/ticket-types")),
                Arguments.of(HttpMethod.PATCH, mainPath("/events/1/ticket-types/1")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1/ticket-types/1")),
                Arguments.of(HttpMethod.POST, mainPath("/events/1/check-ins")),

                Arguments.of(HttpMethod.POST, mainPath("/events/1/invitations")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1/invitations")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1/invitations/1")),
                Arguments.of(HttpMethod.POST, mainPath("/me/invitations/1/acceptInvitation")),
                Arguments.of(HttpMethod.POST, mainPath("/me/invitations/1/declineInvitation")),
                Arguments.of(HttpMethod.GET, mainPath("/me/invitations")),
                Arguments.of(HttpMethod.POST, mainPath("/events/1/participants")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1/participants/me")),
                Arguments.of(HttpMethod.DELETE, mainPath("events/1/participants/1")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1/participants")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1/participants/me/ticket")),
                Arguments.of(HttpMethod.PATCH, mainPath("/events/1/image")),
                Arguments.of(HttpMethod.PATCH, mainPath("/me")),
                Arguments.of(HttpMethod.GET, mainPath("/me"))
        );
    }

    private static String mainPath(String subPath) {
        return ApiPaths.BASE + subPath;
    }
}
