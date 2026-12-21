package com.tgle.planner.config;

import com.tgle.planner.clock.TestClock;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

@TestConfiguration(proxyBeanMethods = false)
@Profile("test")
public class TimeTestConfig {

    @Bean
    @Primary
    TestClock clock() {
        return new TestClock();
    }
}
