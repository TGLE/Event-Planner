package com.tgle.planner.account.presentation;

import com.tgle.planner.account.application.dto.command.AccountUpdateCommand;
import com.tgle.planner.account.application.dto.result.AccountResult;
import com.tgle.planner.account.presentation.dto.request.AccountUpdateRequest;
import com.tgle.planner.account.presentation.dto.response.AccountResponse;
import com.tgle.planner.core.dto.ApiResponse;
import com.tgle.planner.account.presentation.dto.request.ChangePasswordRequest;
import com.tgle.planner.account.application.AccountService;
import com.tgle.planner.account.presentation.dto.request.ChangeEmailRequest;
import com.tgle.planner.account.presentation.dto.request.VerifyEmailChangeRequest;
import com.tgle.planner.core.security.CookieService;
import com.tgle.planner.token.domain.TokenType;
import com.tgle.planner.user.infrastructure.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class AccountController {

    private final AccountMapper mapper;
    private final AccountService accountService;
    private final CookieService cookieService;

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        accountService.changePassword(mapper.toCommand(request, userPrincipal.getId()));
        ResponseCookie cookie = cookieService.removeTokenCookie(TokenType.REFRESH);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.of("Your password has been changed"));
    }

    @PostMapping("/change-email")
    public ResponseEntity<Void> changeEmail(
            @Valid @RequestBody ChangeEmailRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        accountService.changeEmail(mapper.toCommand(request, userPrincipal.getId()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/verify-email-change")
    public ResponseEntity<Void> verifyEmailChange(
            @Valid @RequestBody VerifyEmailChangeRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        accountService.verifyEmailChange(mapper.toCommand(request, userPrincipal.getId()));
        ResponseCookie cookie = cookieService.removeTokenCookie(TokenType.REFRESH);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    @PatchMapping
    public ResponseEntity<AccountResponse> updateAccount(
            @Valid @RequestBody AccountUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        AccountUpdateCommand command = mapper.toCommand(request, userPrincipal.getId());
        AccountResult result = accountService.updateAccount(command);
        return ResponseEntity.ok(mapper.toResponse(result));
    }

    @GetMapping
    public ResponseEntity<AccountResponse> getAccount(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        AccountResult result = accountService.getAccount(principal.getId());
        return ResponseEntity.ok(mapper.toResponse(result));
    }

    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        accountService.logoutAll(userPrincipal.getId());
        ResponseCookie cookie = cookieService.removeTokenCookie(TokenType.REFRESH);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }
}
