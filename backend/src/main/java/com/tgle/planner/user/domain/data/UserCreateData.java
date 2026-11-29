package com.tgle.planner.user.domain.data;

public record UserCreateData(
        String firstName,
        String lastName,
        String email
) {
}
