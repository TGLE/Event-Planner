package com.tgle.planner.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import java.io.IOException;
import java.nio.file.Files;

@TestConfiguration(proxyBeanMethods = false)
public class StorageTestConfig {

    @Bean
    public TestStorageDirectory testStorageDirectory() throws IOException {
        return new TestStorageDirectory(Files.createTempDirectory("Integration-test-storage-"));
    }

    @Bean
    public DynamicPropertyRegistrar storagePropertiesRegistrar(TestStorageDirectory testStorageDirectory) {
        return registry -> registry.add("application.backend.storage.base-directory",
                () -> testStorageDirectory.path().toString());
    }
}
