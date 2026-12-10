package com.tgle.planner.user.factory;

import com.tgle.planner.user.enums.ProfileVisibility;
import com.tgle.planner.user.enums.Role;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;

import java.util.Map;
import java.util.Set;

public final class UserTestFactory {

    private UserTestFactory() {}

    public static UserEntity createPublicUser(Long publicId, String firstName, String lastName) {
        return publicBuilder(publicId, firstName, lastName).build();
    }

    public static UserEntity createPrivateUser(Long publicId, String firstName, String lastName) {
        return privateBuilder(publicId, firstName, lastName).build();
    }

    public static UserEntity.UserEntityBuilder publicBuilder(Long publicId, String firstName, String lastName) {
        return defaultBuilder(publicId, firstName, lastName, ProfileVisibility.PUBLIC);
    }

    public static UserEntity.UserEntityBuilder privateBuilder(Long publicId, String firstName, String lastName) {
        return defaultBuilder(publicId, firstName, lastName, ProfileVisibility.PRIVATE);
    }

    public static UserEntity.UserEntityBuilder defaultBuilder(
            Long publicId, String firstName, String lastName, ProfileVisibility visibility
    ) {
        String email = firstName + lastName + "@gmail.com";
        return defaultBuilder(publicId, firstName, lastName, email, visibility);
    }

    public static UserEntity.UserEntityBuilder defaultBuilder(
            Long publicId, String firstName, String lastName, String email, ProfileVisibility visibility
    ) {
        return UserEntity.builder()
                .publicId(publicId)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .password("password")
                .roles(Set.of(Role.USER))
                .enabled(true)
                .visibility(visibility)
                .cooldowns(Map.of());
    }
}
