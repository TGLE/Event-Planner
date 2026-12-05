package com.tgle.planner.account.integrationtest;

import com.tgle.planner.account.baseintegration.BaseAccountControllerTest;
import com.tgle.planner.account.presentation.dto.response.AccountResponse;
import com.tgle.planner.user.enums.ProfileVisibility;
import com.tgle.planner.user.infrastructure.persistence.UserJpaRepository;
import com.tgle.planner.util.JwtTestUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;

public class AccountGetControllerTest extends BaseAccountControllerTest {

    @Test
    void shouldReturnOkWhenOwnAccount() {
        getAccount()
                .expectStatus().isOk()
                .expectBody(AccountResponse.class)
                .value(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.publicId()).isEqualTo(1L);
                    assertThat(response.firstName()).isEqualTo("John");
                    assertThat(response.lastName()).isEqualTo("Doe");
                    assertThat(response.email()).isEqualTo("JohnDoe@gmail.com");
                    assertThat(response.visibility()).isEqualTo(ProfileVisibility.PRIVATE);
                });
    }

    @Test
    void shouldReturnOkExcludingPasswordAndRolesFields() {
        getAccount()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.password").doesNotExist()
                .jsonPath("$.roles").doesNotExist();
    }

    private RestTestClient.ResponseSpec getAccount() {
        return getAccount(accessToken);
    }

    private RestTestClient.ResponseSpec getAccount(String accessToken) {
        return restTestClient.get()
                .uri(ACCOUNT_PATH)
                .headers(httpHeaders -> httpHeaders.setBearerAuth(accessToken))
                .exchange();
    }
}
