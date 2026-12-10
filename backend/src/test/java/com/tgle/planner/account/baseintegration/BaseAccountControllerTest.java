package com.tgle.planner.account.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.BaseControllerTest;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;

public abstract class BaseAccountControllerTest extends BaseControllerTest {

    protected static final String ACCOUNT_PATH = ApiPaths.ACCOUNT;

    protected UserEntity user;

    @BeforeEach
    void setUp() {
        user = signIn(1L, "John", "Doe");
    }
}
