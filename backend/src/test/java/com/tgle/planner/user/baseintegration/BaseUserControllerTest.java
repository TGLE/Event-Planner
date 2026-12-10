package com.tgle.planner.user.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.BaseControllerTest;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;

public abstract class BaseUserControllerTest extends BaseControllerTest {

    protected static final String USER_PATH = ApiPaths.USERS;

    protected UserEntity user;

    @BeforeEach
    void setUp() {
        user = signIn(1L, "John", "Doe");
    }

    protected String userPath(Long publicId) {
        return USER_PATH + "/" + publicId;
    }
}
