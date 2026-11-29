package com.tgle.planner.account.integrationtest;

import com.tgle.planner.account.baseintegration.BaseAccountControllerTest;
import com.tgle.planner.account.presentation.dto.request.AccountUpdateRequest;
import com.tgle.planner.account.presentation.dto.response.AccountResponse;
import com.tgle.planner.core.errorhandling.ErrorCode;
import com.tgle.planner.core.errorhandling.ErrorResponse;
import com.tgle.planner.user.enums.ProfileVisibility;
import com.tgle.planner.user.enums.Role;
import com.tgle.planner.user.infrastructure.persistence.UserJpaRepository;
import com.tgle.planner.util.JwtTestUtil;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class AccountUpdateControllerTest extends BaseAccountControllerTest {

    @Test
    void shouldReturnOkWhenRequestIsValid() {
        String updatedFirstName = "Updated John";
        String updatedLastName = "Updated Doe";
        ProfileVisibility updatedVisibility = ProfileVisibility.PUBLIC;
        String originalEmail = user.getEmail();

        AccountUpdateRequest request = new AccountUpdateRequest(
                updatedFirstName,
                updatedLastName,
                updatedVisibility
        );

        update(request)
                .expectStatus().isOk()
                .expectBody(AccountResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.publicId()).isEqualTo(1L);
                    assertThat(response.firstName()).isEqualTo(updatedFirstName);
                    assertThat(response.lastName()).isEqualTo(updatedLastName);
                    assertThat(response.visibility()).isEqualTo(updatedVisibility);
                    assertThat(response.email()).isEqualTo(originalEmail);
                });

        assertThat(userJpaRepository.findById(user.getId()))
                .hasValueSatisfying(user -> {
                    assertThat(user.getFirstName()).isEqualTo(updatedFirstName);
                    assertThat(user.getLastName()).isEqualTo(updatedLastName);
                    assertThat(user.getVisibility()).isEqualTo(updatedVisibility);
                    assertThat(user.getEmail()).isEqualTo(originalEmail);
                });
    }

    @Test
    void shouldReturnOkWhenUpdatingOneField() {
        String updatedFirstName = "Updated John";
        String originalLastName = user.getLastName();
        ProfileVisibility originalVisibility = user.getVisibility();
        String originalEmail = user.getEmail();

        AccountUpdateRequest request = new AccountUpdateRequest(
                updatedFirstName,
                null,
                null
        );

        update(request)
                .expectStatus().isOk()
                .expectBody(AccountResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.publicId()).isEqualTo(1L);
                    assertThat(response.firstName()).isEqualTo(updatedFirstName);
                    assertThat(response.lastName()).isEqualTo(originalLastName);
                    assertThat(response.visibility()).isEqualTo(originalVisibility);
                    assertThat(response.email()).isEqualTo(originalEmail);
                });

        assertThat(userJpaRepository.findById(user.getId()))
                .hasValueSatisfying(user -> {
                    assertThat(user.getFirstName()).isEqualTo(updatedFirstName);
                    assertThat(user.getLastName()).isEqualTo(originalLastName);
                    assertThat(user.getVisibility()).isEqualTo(originalVisibility);
                    assertThat(user.getEmail()).isEqualTo(originalEmail);
                });
    }

    @Test
    void shouldReturnBadRequestWhenFirstNameIsBlank() {
        AccountUpdateRequest request = new AccountUpdateRequest(
                "",
                null,
                null
        );

        update(request)
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.errorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED.getCode());
                    assertThat(response.validationErrors()).containsEntry("firstName", "Field must not be blank");
                });
    }

    @Test
    void shouldIgnoreNonUpdatableFields() {
        String updatedFirstName = "Updated John";
        String originalPassword = user.getPassword();

        Map<String, Object> body = Map.of(
                "firstName", updatedFirstName,
                "email", "Johnny@gmail.com",
                "password", "123456789",
                "roles", List.of("ADMIN")
        );

        update(body)
                .expectStatus().isOk();

        assertThat(userJpaRepository.findById(user.getId()))
                .hasValueSatisfying(user -> {
                    assertThat(user.getFirstName()).isEqualTo(updatedFirstName);
                    assertThat(user.getEmail()).isEqualTo("JohnDoe@gmail.com");
                    assertThat(user.getPassword()).isEqualTo(originalPassword);
                    assertThat(user.getRoles()).containsExactly(Role.USER);
                });
    }

    private RestTestClient.ResponseSpec update(Object body) {
        return restTestClient.patch()
                .uri(ACCOUNT_PATH)
                .headers(httpHeaders -> {
                    httpHeaders.setBearerAuth(accessToken);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                })
                .body(body)
                .exchange();
    }
}
