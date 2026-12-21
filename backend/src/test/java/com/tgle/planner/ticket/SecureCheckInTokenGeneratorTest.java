package com.tgle.planner.ticket;

import com.tgle.planner.ticket.infrastructure.adapter.SecureCheckInTokenGenerator;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class SecureCheckInTokenGeneratorTest {

    private final SecureCheckInTokenGenerator generator = new SecureCheckInTokenGenerator();

    @Test
    void shouldGenerateSafeTokenWith22Characters() {
        assertThat(generator.generate())
                .hasSize(22)
                .matches("^[A-Za-z0-9_-]+$");
    }

    @Test
    void shouldGenerateUniqueTokens() {
        int sampleSize = 1000;
        Set<String> tokens = Stream.generate(generator::generate)
                .limit(sampleSize)
                .collect(Collectors.toSet());

        assertThat(tokens)
                .hasSize(sampleSize);
    }
}
