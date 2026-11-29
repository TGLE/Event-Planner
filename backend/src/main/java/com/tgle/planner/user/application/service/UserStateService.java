package com.tgle.planner.user.application.service;

import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.domain.UserRepository;
import com.tgle.planner.user.domain.data.UserUpdateData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserStateService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;

    @Transactional
    public void enableUser(User user) {
        User enabledUser = user.enable();
        userRepository.save(enabledUser);
    }

    @Transactional
    public User updateUserEmail(User user, String email) {
        User updatedUser = user.updateEmail(email);
        return userRepository.save(updatedUser);
    }

    @Transactional
    public User updateUserPassword(User user, String newPassword) {
        User updatedUser = user.updatePassword(passwordService.encode(newPassword));
        return userRepository.save(updatedUser);
    }

    @Transactional
    public User updateUser(User user, UserUpdateData data) {
        User updatedUser = user.update(data);
        return userRepository.save(updatedUser);
    }
}
