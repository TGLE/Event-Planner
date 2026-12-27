package com.tgle.planner.invitation.baseintegration;

import com.tgle.planner.event.baseintegration.BaseEventControllerTest;
import com.tgle.planner.invitation.infrastructure.persistence.repository.InvitationJpaRepository;
import com.tgle.planner.user.factory.UserTestFactory;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class BaseInvitationControllerTest extends BaseEventControllerTest {

    @Autowired
    protected InvitationJpaRepository invitationJpaRepository;

    @Override
    @BeforeEach
    protected void setUp() {
        super.setUp();
        user = userJpaRepository.save(UserTestFactory.createPrivateUser(2L, "Jane", "Doe"));
    }
}
