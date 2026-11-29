package com.tgle.planner.user.application.service;

import com.tgle.planner.event.domain.SnowflakeIdGenerator;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.domain.UserFactory;
import com.tgle.planner.user.domain.UserRepository;
import com.tgle.planner.user.domain.data.UserCreateData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserCreationService {

    private final UserRepository userRepository;
    private final UserFactory userFactory;
    private final PasswordService passwordService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public User createDefaultUser(UserCreateData data, String password) {
        Long publicId = snowflakeIdGenerator.nextId();
        String hashedPassword = passwordService.encode(password);
        User user = userFactory.createDefault(data, publicId, hashedPassword);
        return userRepository.save(user);
    }

    public User createAdminUser(UserCreateData data, String password) {
        Long publicId = snowflakeIdGenerator.nextId();
        String hashedPassword = passwordService.encode(password);
        User user = userFactory.createAdmin(data, publicId, hashedPassword);
        return userRepository.save(user);
    }
}
