package com.tgle.planner.user.integrationtest;

import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.user.baseintegration.BaseUserControllerTest;
import com.tgle.planner.user.factory.UserTestFactory;
import com.tgle.planner.user.presentation.dto.response.PublicUserSummaryResponse;
import com.tgle.planner.util.JsonPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

public class UserSearchControllerTest extends BaseUserControllerTest {

    @Nested
    class Filtering {

        @BeforeEach
        void setUpUsers() {
            userJpaRepository.saveAll(List.of(
                    UserTestFactory.createPublicUser(2L, "John", "Smith"),
                    UserTestFactory.createPublicUser(3L, "John", "Kramer"),
                    UserTestFactory.createPublicUser(4L, "Jane", "Doe")
            ));
        }

        @Test
        void shouldReturnResultFindingOnlyDiscoverableUserByQuery() {
            search("John")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(2);
                        assertThat(response.getContent())
                                .extracting(PublicUserSummaryResponse::publicId, PublicUserSummaryResponse::displayName)
                                .containsExactlyInAnyOrder(
                                        tuple(2L, "John Smith"),
                                        tuple(3L, "John Kramer")
                                );
                    });
        }

        @Test
        void shouldReturnResultWhenFilteringBySearchTermsInAnyOrder() {
            search("DOE jane")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(1);
                        assertThat(response.getContent())
                                .extracting(PublicUserSummaryResponse::publicId, PublicUserSummaryResponse::displayName)
                                .containsExactly(tuple(4L, "Jane Doe"));
                    });
        }

        @Test
        void shouldReturnEmptyResultWhenFilteringByWildcardsLiterals() {
            search("ja%")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(0);
                    });
        }
    }

    @Nested
    class Sorting {

        @BeforeEach
        void setUpUsers() {
            userJpaRepository.saveAll(List.of(
                    UserTestFactory.createPublicUser(2L, "John", "Smith"),
                    UserTestFactory.createPublicUser(3L, "John", "Kramer"),
                    UserTestFactory.createPublicUser(4L, "John", "Pork")
            ));
        }

        @Test
        void shouldReturnResultWhenSortingByNameDefault() {
            search("John")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getTotalElements()).isEqualTo(3);
                        assertThat(response.getContent())
                                .extracting(PublicUserSummaryResponse::publicId)
                                .containsExactly(3L, 4L, 2L);
                    });
        }

        @Test
        void shouldReturnResultWhenSortingByNewestFirst() {
            search("John", "NEWEST")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicUserSummaryResponse::publicId)
                                .containsExactly(4L, 3L, 2L);
                    });
        }

        @Test
        void shouldReturnResultWhenSortingByOldestFirst() {
            search("John", "OLDEST")
                    .expectStatus().isOk()
                    .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                    .value(response -> {
                        assertThat(response).isNotNull();
                        assertThat(response.getContent())
                                .extracting(PublicUserSummaryResponse::publicId)
                                .containsExactly(2L, 3L, 4L);
                    });
        }
    }

    @Test
    void shouldReturnResultExcludingPrivateUser() {
        userJpaRepository.saveAll(List.of(
                UserTestFactory.createPublicUser(2L, "John", "Smith"),
                UserTestFactory.createPrivateUser(3L, "John", "Kramer")
        ));

        search("John")
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getTotalElements()).isEqualTo(1);
                    assertThat(response.getContent())
                            .extracting(PublicUserSummaryResponse::publicId, PublicUserSummaryResponse::displayName)
                            .containsExactly(tuple(2L, "John Smith"));
                });
    }

    @Test
    void shouldReturnResultExcludingDisabledAndLockedUser() {
        userJpaRepository.saveAll(List.of(
                UserTestFactory.createPublicUser(2L, "John", "Smith"),
                UserTestFactory.publicBuilder(3L, "John", "Kramer").enabled(false).build(),
                UserTestFactory.publicBuilder(4L, "John", "Pork").locked(true).build()
        ));

        search("John")
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getTotalElements()).isEqualTo(1);
                    assertThat(response.getContent())
                            .extracting(PublicUserSummaryResponse::publicId, PublicUserSummaryResponse::displayName)
                            .containsExactly(tuple(2L, "John Smith"));
                });
    }

    @Test
    void shouldReturnEmptyResultWhenFilteringByEmail() {
        userJpaRepository.save(UserTestFactory.createPublicUser(2L, "John", "Smith"));

        search("JohnSmith@gmail.com")
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<JsonPage<PublicUserSummaryResponse>>() {})
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getTotalElements()).isEqualTo(0);
                });
    }

    @Test
    void shouldReturnResultExcludingPrivateFields() {
        userJpaRepository.save(UserTestFactory.createPublicUser(2L, "John", "Smith"));

        search("John Smith")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content[0].email").doesNotExist()
                .jsonPath("$.content[0].password").doesNotExist();
    }

    @Test
    void shouldReturnBadRequestWhenQueryIsBlank() {
        search("")
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).extractingByKey("query").asString()
                            .contains("size must be between 2 and 100", "must not be blank");
                });
    }

    private RestTestClient.ResponseSpec search(String query) {
        return search(query, null);
    }

    private RestTestClient.ResponseSpec search(String query, String sort) {
        return restTestClient.get()
                .uri(uriBuilder -> {
                    uriBuilder
                            .path(USER_PATH)
                            .queryParam("query", query);
                    if (sort != null) {
                        uriBuilder.queryParam("sortOption", sort);
                    }
                    return uriBuilder.build();
                })
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
