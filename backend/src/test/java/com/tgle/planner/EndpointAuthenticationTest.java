package com.tgle.planner;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class EndpointAuthenticationTest extends BaseIntegrationTest {

    @ParameterizedTest(name = "{0} {1} requires authentication")
    @MethodSource("protectedEndpoints")
    void shouldReturnUnauthorizedWithoutAccessToken(HttpMethod method, String path) {
        restTestClient.method(method)
                .uri(path)
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @ParameterizedTest(name = "{0} {1} is publicly accessible")
    @MethodSource("publicEndpoints")
    void shouldAllowPublicEndpointWithoutAccessToken(HttpMethod method, String path) {
        restTestClient.method(method)
                .uri(path)
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    static Stream<Arguments> protectedEndpoints() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, mainPath("/events")),
                Arguments.of(HttpMethod.PATCH, mainPath("/events/1")),
                Arguments.of(HttpMethod.POST, mainPath("/events/publish")),
                Arguments.of(HttpMethod.POST, mainPath("/events/cancel")),
                Arguments.of(HttpMethod.POST, mainPath("/events/restore")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1")),

                Arguments.of(HttpMethod.GET, mainPath("/me/events")),

                Arguments.of(HttpMethod.PUT, mainPath("/events/1/bookmark")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1/bookmark")),
                Arguments.of(HttpMethod.GET, mainPath("/me/bookmarks")),

                Arguments.of(HttpMethod.POST, mainPath("/events/1/ticket-types")),
                Arguments.of(HttpMethod.PATCH, mainPath("/events/1/ticket-types/1")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1/ticket-types/1")),
                Arguments.of(HttpMethod.POST, mainPath("/events/1/check-ins")),

                Arguments.of(HttpMethod.GET, mainPath("/me/notifications")),
                Arguments.of(HttpMethod.GET, mainPath("/me/notifications/unread-count")),
                Arguments.of(HttpMethod.PATCH, mainPath("/me/notifications/1/read")),
                Arguments.of(HttpMethod.PATCH, mainPath("/me/notifications/read-all")),
                Arguments.of(HttpMethod.GET, mainPath("/me/notifications/stream")),

                Arguments.of(HttpMethod.POST, mainPath("/events/1/invitations")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1/invitations")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1/invitations/1")),
                Arguments.of(HttpMethod.POST, mainPath("/me/invitations/1/acceptInvitation")),
                Arguments.of(HttpMethod.POST, mainPath("/me/invitations/1/declineInvitation")),
                Arguments.of(HttpMethod.GET, mainPath("/me/invitations")),
                Arguments.of(HttpMethod.POST, mainPath("/events/1/participants")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1/participants/me")),
                Arguments.of(HttpMethod.DELETE, mainPath("/events/1/participants/1")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1/participants")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1/participants/me/ticket")),
                Arguments.of(HttpMethod.PATCH, mainPath("/events/1/image")),
                Arguments.of(HttpMethod.PATCH, mainPath("/me")),
                Arguments.of(HttpMethod.GET, mainPath("/me"))
        );
    }

    static Stream<Arguments> publicEndpoints() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, mainPath("/auth/register")),
                Arguments.of(HttpMethod.POST, mainPath("/auth/login")),
                Arguments.of(HttpMethod.POST, mainPath("/auth/verify-email")),
                Arguments.of(HttpMethod.POST, mainPath("/auth/resend-verification-email")),
                Arguments.of(HttpMethod.POST, mainPath("/auth/refresh")),
                Arguments.of(HttpMethod.POST, mainPath("/auth/logout")),
                Arguments.of(HttpMethod.POST, mainPath("/auth/forgot-password")),
                Arguments.of(HttpMethod.POST, mainPath("/auth/verify-password-reset")),
                Arguments.of(HttpMethod.POST, mainPath("/auth/reset-password")),

                Arguments.of(HttpMethod.GET, mainPath("/users")),
                Arguments.of(HttpMethod.GET, mainPath("/users/1")),
                Arguments.of(HttpMethod.GET, mainPath("/users/1/events")),

                Arguments.of(HttpMethod.GET, mainPath("/events")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1/image")),
                Arguments.of(HttpMethod.GET, mainPath("/events/1/ticket-types"))
        );
    }

    private static String mainPath(String subPath) {
        return ApiPaths.BASE + subPath;
    }
}
