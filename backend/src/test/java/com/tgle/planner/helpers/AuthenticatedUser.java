package com.tgle.planner.helpers;

import com.tgle.planner.user.infrastructure.persistence.UserEntity;

public record AuthenticatedUser(
        UserEntity user,
        String accessToken
) {
}
