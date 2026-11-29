package com.tgle.planner.account.presentation;

import com.tgle.planner.account.application.dto.command.AccountUpdateCommand;
import com.tgle.planner.account.application.dto.command.ChangeEmailCommand;
import com.tgle.planner.account.application.dto.command.ChangePasswordCommand;
import com.tgle.planner.account.application.dto.command.VerifyEmailChangeCommand;
import com.tgle.planner.account.application.dto.result.AccountResult;
import com.tgle.planner.account.presentation.dto.request.AccountUpdateRequest;
import com.tgle.planner.account.presentation.dto.request.ChangeEmailRequest;
import com.tgle.planner.account.presentation.dto.request.ChangePasswordRequest;
import com.tgle.planner.account.presentation.dto.request.VerifyEmailChangeRequest;
import com.tgle.planner.account.presentation.dto.response.AccountResponse;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.domain.data.UserUpdateData;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AccountMapper {
    AccountUpdateCommand toCommand(AccountUpdateRequest request, Long userId);
    UserUpdateData toData(AccountUpdateCommand command);

    AccountResponse toResponse(AccountResult result);
    AccountResult toResult(User user);

    ChangePasswordCommand toCommand(ChangePasswordRequest request, Long userId);
    ChangeEmailCommand toCommand(ChangeEmailRequest request, Long userId);
    VerifyEmailChangeCommand toCommand(VerifyEmailChangeRequest request, Long userId);
}
