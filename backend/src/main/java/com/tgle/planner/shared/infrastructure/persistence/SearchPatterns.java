package com.tgle.planner.shared.infrastructure.persistence;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class SearchPatterns {
    private static final int MAX_TERMS = 10;

    private SearchPatterns() {}

    public static List<String> terms(String search) {
        String normalized = normalize(search);
        if (normalized.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(normalized.split("\\s+"))
                .distinct()
                .limit(MAX_TERMS)
                .toList();
    }

    public static String normalize(String search) {
        if (search == null || search.isBlank()) {
            return "";
        }
        return search.trim().toLowerCase(Locale.ROOT);
    }

    public static String contains(String term) {
        return "%" + escapeLike(term) + "%";
    }

    public static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
