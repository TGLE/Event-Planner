package com.tgle.planner.config;

import org.springframework.beans.factory.DisposableBean;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

public record TestStorageDirectory(
        Path path
) implements DisposableBean {
    public void cleanContents() throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        try (Stream<Path> files = Files.walk(path)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                if (!file.equals(path)) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    @Override
    public void destroy() throws Exception {
        cleanContents();
        Files.deleteIfExists(path);
    }
}
