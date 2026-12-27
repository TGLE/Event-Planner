package com.tgle.planner.notification.baseintegration;

import com.tgle.planner.BaseControllerTest;
import com.tgle.planner.notification.infrastructure.persistence.model.NotificationEntity;
import org.junit.jupiter.api.BeforeEach;

public abstract class BaseNotificationControllerTest extends BaseControllerTest {

    protected NotificationEntity notification;

    @BeforeEach
    protected void setUp() {
        user = signIn(1L, "John", "Doe");
    }
}
