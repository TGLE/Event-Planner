package com.tgle.planner.core.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "application.backend.notification")
public record NotificationProperties(
        @DefaultValue("30m")
        Duration sseTimeout,

        @DefaultValue("5")
        int maxConnectionPerUser
) {
}
