package com.tgle.planner.core.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "application.backend.event")
public record EventProperties(
        @DefaultValue("1m")
        Duration finishInterval,

        @DefaultValue("30s")
        Duration finishInitialDelay,

        @DefaultValue("30d")
        Duration deleteRetention,

        @DefaultValue("0 0 4 * * *")
        String purgeCron
) {
}
