package com.tgle.planner;

import com.tgle.planner.clock.TestClock;
import com.tgle.planner.config.DatabaseCleanerConfig;
import com.tgle.planner.config.TestcontainersConfig;
import com.tgle.planner.config.TimeTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.ThreadPoolExecutor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("test")
@Import({DatabaseCleanerConfig.class, TestcontainersConfig.class, TimeTestConfig.class})
public abstract class BaseIntegrationTest {

    @Autowired
    protected RestTestClient restTestClient;

    @Autowired
    protected TestClock testClock;

    @Autowired
    private DatabaseCleaner databaseCleaner;

    @Autowired
    @Qualifier("asyncExecutor")
    private ThreadPoolTaskExecutor asyncExecutor;

    @TempDir
    protected static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("application.backend.storage.base-directory", tempDir::toString);
    }

    @BeforeEach
    void resetTestState() {
        testClock.reset();
        databaseCleaner.clean();
    }

    public void awaitAsyncIdle() {
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    ThreadPoolExecutor pool = asyncExecutor.getThreadPoolExecutor();
                    assertThat(pool.getCompletedTaskCount()).isEqualTo(pool.getTaskCount());
                });
    }
}
