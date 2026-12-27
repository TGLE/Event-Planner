package com.tgle.planner.user.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.BaseControllerTest;
import org.junit.jupiter.api.BeforeEach;

public abstract class BaseUserControllerTest extends BaseControllerTest {

    protected static final String USER_PATH = ApiPaths.USERS;
    protected static final String ACCOUNT_PATH = ApiPaths.ACCOUNT;

    @BeforeEach
    void setUp() {
        user = signIn(1L, "John", "Doe");
    }

    protected String userPath(Long publicId) {
        return USER_PATH + "/" + publicId;
    }
}
