package com.tgle.planner.user.application.service;

import com.tgle.planner.token.domain.TokenType;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.domain.data.UserCreateData;
import com.tgle.planner.user.domain.data.UserUpdateData;
import com.tgle.planner.user.infrastructure.projections.PublicUserSummary;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import com.tgle.planner.user.presentation.UserMapper;
import com.tgle.planner.user.presentation.search.UserSearchCriteria;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper mapper;
    private final CooldownService cooldownService;
    private final UserCreationService userCreationService;
    private final UserLookupService userLookupService;
    private final UserStateService userStateService;

    public User registerUser(UserCreateData data, String password) {
        userLookupService.ensureEmailNotTaken(data.email());
        return userCreationService.createDefaultUser(data, password);
    }

    public User registerAdmin(UserCreateData data, String password) {
        userLookupService.ensureEmailNotTaken(data.email());
        return userCreationService.createAdminUser(data, password);
    }

    public User validateAndAdvanceCooldown(User user, TokenType type) {
        cooldownService.checkTokenCooldown(user, type);
        return cooldownService.advanceTokenCooldown(user, type);
    }

    public User getPublicProfile(Long publicId, UserPrincipal userPrincipal) {
        User user = userLookupService.findByPublicId(publicId);
        Long userId = userPrincipal != null ? userPrincipal.getId() : null;
        user.ensureProfileViewableBy(userId);
        return user;
    }

    public User findEnabledUser(Long id) {
        User user = userLookupService.findById(id);
        user.ensureEnabled();
        return user;
    }

    public User findEnabledUser(String email) {
        User user = userLookupService.findByEmail(email);
        user.ensureEnabled();
        return user;
    }

    public User findUnverifiedUser(String email) {
        User user = userLookupService.findByEmail(email);
        user.ensureNotEnabled();
        return user;
    }

    public User findUserById(Long id) {
        return userLookupService.findById(id);
    }

    public User updateUserPassword(User user, String newPassword) {
        return userStateService.updateUserPassword(user, newPassword);
    }

    public User updateUserEmail(User user, String newEmail) {
        return userStateService.updateUserEmail(user, newEmail);
    }

    public User updateUser(User user, UserUpdateData data) {
        return userStateService.updateUser(user, data);
    }

    public Page<PublicUserSummary> searchUsers(UserSearchCriteria criteria, Pageable pageable) {
        return userLookupService.searchUsers(criteria, pageable);
    }

    public void ensureUniqueEmailAndNotTaken(User user, String email) {
        user.ensureUniqueEmail(email);
        userLookupService.ensureEmailNotTaken(email);
    }

    public void enableUser(User user) {
        userStateService.enableUser(user);
    }
}
