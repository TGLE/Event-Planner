package com.tgle.planner.account.application;

import com.tgle.planner.account.application.dto.command.AccountUpdateCommand;
import com.tgle.planner.account.application.dto.command.ChangeEmailCommand;
import com.tgle.planner.account.application.dto.command.ChangePasswordCommand;
import com.tgle.planner.account.application.dto.command.VerifyEmailChangeCommand;
import com.tgle.planner.account.application.dto.result.AccountResult;
import com.tgle.planner.account.application.event.PasswordChangeConfirmedEvent;
import com.tgle.planner.account.application.event.EmailChangeRequestedEvent;
import com.tgle.planner.account.application.event.EmailChangeConfirmedEvent;
import com.tgle.planner.account.presentation.AccountMapper;
import com.tgle.planner.token.domain.Token;
import com.tgle.planner.token.domain.TokenType;
import com.tgle.planner.token.application.service.TokenService;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.application.service.PasswordService;
import com.tgle.planner.user.application.service.UserService;
import com.tgle.planner.user.domain.data.UserUpdateData;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final PasswordService passwordService;
    private final TokenService tokenService;
    private final UserService userService;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final AccountMapper mapper;

    @Transactional
    public void changePassword(ChangePasswordCommand command) {
        User user = userService.findEnabledUser(command.userId());
        passwordService.validateCurrentPassword(user, command.currentPassword());
        String newPassword = command.newPassword();
        passwordService.validateNewPassword(user, newPassword);
        User updatedUser = userService.updateUserPassword(user, newPassword);
        tokenService.revokeAllRefreshTokens(updatedUser.getId());
        applicationEventPublisher.publishEvent(
                new PasswordChangeConfirmedEvent(updatedUser.getFullName(), updatedUser.getEmail())
        );
    }

    @Transactional
    public void changeEmail(ChangeEmailCommand command) {
        User user = userService.findEnabledUser(command.userId());
        passwordService.validateCurrentPassword(user, command.currentPassword());
        String newEmail = command.newEmail();
        userService.ensureUniqueEmailAndNotTaken(user, newEmail);
        User updatedUser = userService.validateAndAdvanceCooldown(user, TokenType.EMAIL_CHANGE);
        String token = tokenService.issueEmailChangeToken(updatedUser.getId(), newEmail);
        applicationEventPublisher.publishEvent(
                new EmailChangeRequestedEvent(updatedUser.getFullName(), newEmail, token)
        );
    }

    @Transactional
    public void verifyEmailChange(VerifyEmailChangeCommand command) {
        Long userId = command.userId();
        User user = userService.findEnabledUser(userId);
        String oldEmail = user.getEmail();
        Token token = tokenService.verifyAndUseToken(userId, command.tokenValue(), TokenType.EMAIL_CHANGE);
        String newEmail = (String) token.getPayload().get("pendingEmail");
        User updatedUser = userService.updateUserEmail(user, newEmail);
        tokenService.revokeAllRefreshTokens(updatedUser.getId());
        applicationEventPublisher.publishEvent(
                new EmailChangeConfirmedEvent(updatedUser.getFullName(), oldEmail, newEmail)
        );
    }

    @Transactional
    public AccountResult updateAccount(AccountUpdateCommand command) {
        User user = userService.findUserById(command.userId());
        UserUpdateData data = mapper.toData(command);
        User updatedUser = userService.updateUser(user, data);
        return mapper.toResult(updatedUser);
    }

    @Transactional(readOnly = true)
    public AccountResult getAccount(Long userId) {
        User user = userService.findUserById(userId);
        return mapper.toResult(user);
    }

    @Transactional
    public void logoutAll(Long userId) {
        tokenService.revokeAllRefreshTokens(userId);
    }
}
