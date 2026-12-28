package com.tgle.planner.core.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.backend.mail")
public record EmailProperties(
        String sender
) {
}
