package com.tgle.planner;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Statement;
import java.util.List;

public class DatabaseCleaner {

    private static final List<String> TABLES = List.of(
            "user_roles",
            "token_cooldowns",
            "events",
            "event_bookmarks",
            "event_invitations",
            "event_participants",
            "event_tickets",
            "event_ticket_types",
            "notifications",
            "tokens",
            "users"
    );

    private final JdbcTemplate jdbcTemplate;

    public DatabaseCleaner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void clean() {
        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET FOREIGN_KEY_CHECKS = 0");
                try {
                    for (String table: TABLES) {
                        statement.execute("DELETE FROM " + table);
                    }
                } finally {
                    statement.execute("SET FOREIGN_KEY_CHECKS = 1");
                }
            }
            return null;
        });
    }
}
