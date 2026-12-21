package com.tgle.planner.core.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "application.backend.invitation")
public record InvitationProperties(
        @DefaultValue("7d")
        Duration ttl
) {
}
