package com.tgle.planner.invitation.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;

public abstract class BaseUserInvitationControllerTest extends BaseInvitationControllerTest {

    @Override
    @BeforeEach
    protected void setUp() {
        user = signIn(1L, "John", "Doe");
        organizer = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
    }

    protected String userInvitationPath(Long eventPublicId) {
        return ApiPaths.MY_INVITATIONS + "/" + eventPublicId;
    }
}
