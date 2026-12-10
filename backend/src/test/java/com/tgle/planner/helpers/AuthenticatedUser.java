package com.tgle.planner.helpers;

import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;

public record AuthenticatedUser(
        UserEntity user,
        String accessToken
) {
}
