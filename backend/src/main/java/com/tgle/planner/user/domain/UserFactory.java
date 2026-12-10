package com.tgle.planner.user.domain;

import com.tgle.planner.user.domain.data.UserCreateData;
import com.tgle.planner.user.enums.Role;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class UserFactory {

    public User createDefault(UserCreateData data, Long publicId, String password) {
        return User.create(data, publicId, password, Set.of(Role.USER), false);
    }

    public User createAdmin(UserCreateData data, Long publicId, String password) {
        return User.create(data, publicId, password, Set.of(Role.USER, Role.ADMIN), true);
    }
}
