package com.tgle.planner.invitation.baseintegration;

import com.tgle.planner.ApiPaths;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;

public abstract class BaseOrganizerInvitationControllerTest extends BaseInvitationControllerTest {

    @BeforeEach
    void setUp() {
        organizer = signIn(1L, "John", "Doe");
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
    }

    protected String invitationPath(Long eventPublicId) {
        return ApiPaths.EVENTS + "/" + eventPublicId + ApiPaths.INVITATIONS;
    }
}
