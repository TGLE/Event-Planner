package com.tgle.planner.core.errorhandling;

import com.tgle.planner.core.errorhandling.exception.*;
import com.tgle.planner.core.security.CookieService;
import com.tgle.planner.token.domain.TokenType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final Clock clock;
    private final CookieService cookieService;

    @ExceptionHandler(PaymentDeclinedException.class)
    public ResponseEntity<ErrorResponse> handlePaymentDeclined(PaymentDeclinedException ex) {
        return buildErrorResponse(ErrorCode.PAYMENT_DECLINED, ex);
    }

    @ExceptionHandler(InvalidPaymentDetailsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidPaymentDetails(InvalidPaymentDetailsException ex) {
        return buildErrorResponse(ErrorCode.VALIDATION_FAILED, ex);
    }

    @ExceptionHandler(InvalidTicketException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTicket(InvalidTicketException ex) {
        return buildErrorResponse(ErrorCode.VALIDATION_FAILED, ex);
    }

    @ExceptionHandler(InvalidTicketTypeException.class)
    public ResponseEntity<ErrorResponse> handleInvalidTicketType(InvalidTicketTypeException ex) {
        return buildErrorResponse(ErrorCode.VALIDATION_FAILED, ex);
    }

    @ExceptionHandler(UserNotViewableException.class)
    public ResponseEntity<ErrorResponse> handleUserNotViewable(UserNotViewableException ex) {
        log.debug("User profile is not viewable: {}", ex.getMessage());
        return buildErrorResponse(ErrorCode.RESOURCE_NOT_FOUND, new ResourceNotFoundException("User"));
    }

    @ExceptionHandler(EventNotViewableException.class)
    public ResponseEntity<ErrorResponse> handleEventNotViewable(EventNotViewableException ex) {
        log.debug("Event is not viewable: {}", ex.getMessage());
        return buildErrorResponse(ErrorCode.RESOURCE_NOT_FOUND, new ResourceNotFoundException("Event"));
    }

    @ExceptionHandler(EventAccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleEventAccessDenied(EventAccessDeniedException ex) {
        return buildErrorResponse(ErrorCode.ACCESS_DENIED, ex);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleParticipantConflict(ConflictException ex) {
        return buildErrorResponse(ErrorCode.DATA_CONFLICT, ex);
    }

    @ExceptionHandler(IllegalEventStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalEventState(IllegalEventStateException ex) {
        return buildErrorResponse(ErrorCode.DATA_CONFLICT, ex);
    }

    @ExceptionHandler(InvalidEventException.class)
    public ResponseEntity<ErrorResponse> handleInvalidEvent(InvalidEventException ex) {
        return buildErrorResponse(ErrorCode.VALIDATION_FAILED, ex);
    }

    @ExceptionHandler(InvalidBearerTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBearerToken(InvalidBearerTokenException ex) {
        return buildErrorResponse(ErrorCode.INVALID_JWT, ex);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        return buildErrorResponse(ErrorCode.AUTHENTICATION_FAILED, ex);
    }

    @ExceptionHandler(InternalAuthenticationServiceException.class)
    public ResponseEntity<ErrorResponse> handleInternalAuthenticationService(
            InternalAuthenticationServiceException ex) {
        return buildErrorResponse(ErrorCode.INVALID_CREDENTIALS, ex);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        return buildErrorResponse(ErrorCode.INVALID_CREDENTIALS, ex);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return buildErrorResponse(ErrorCode.ACCESS_DENIED, ex);
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ErrorResponse> handleLocked(LockedException ex) {
        return buildErrorResponse(ErrorCode.ACCOUNT_LOCKED, ex);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex) {
        return buildErrorResponse(ErrorCode.ACCOUNT_DISABLED, ex);
    }

    @ExceptionHandler(TokenCooldownException.class)
    public ResponseEntity<ErrorResponse> handleTokenCooldown(TokenCooldownException ex) {
        return buildErrorResponse(ErrorCode.TOKEN_COOLDOWN, ex);
    }

    @ExceptionHandler(TokenReuseException.class)
    public ResponseEntity<ErrorResponse> handleTokenReuse(
            TokenReuseException ex, HttpServletRequest request
    ) {
        TokenType tokenType = ex.getTokenType();
        ErrorCode errorCode = ErrorCode.INVALID_TOKEN;
        ResponseEntity<ErrorResponse> response = buildErrorResponse(errorCode, ex);

        if (tokenType != null && tokenType.isStoredInCookie() && cookieService.hasCookie(request, tokenType)) {
            ResponseCookie cookie = cookieService.removeTokenCookie(tokenType);
            return ResponseEntity.status(errorCode.getStatus())
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(response.getBody());
        }
        return response;
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidToken(
            InvalidTokenException ex, HttpServletRequest request
    ) {
        TokenType tokenType = ex.getTokenType();
        boolean isCookieToken = tokenType != null && tokenType.isStoredInCookie();

        ErrorCode errorCode = switch (ex.getReason()) {
            case EXPIRED, REVOKED -> isCookieToken ? ErrorCode.SESSION_EXPIRED : ErrorCode.INVALID_TOKEN;
            case INVALID -> ErrorCode.INVALID_TOKEN;
        };

        if (isCookieToken && cookieService.hasCookie(request, tokenType)) {
            ResponseCookie cookie = cookieService.removeTokenCookie(tokenType);
            ResponseEntity<ErrorResponse> response = buildErrorResponse(errorCode, ex);
            return ResponseEntity.status(errorCode.getStatus())
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(response.getBody());
        }
        return buildErrorResponse(errorCode, ex);
    }

    @ExceptionHandler(UserNotVerifiedException.class)
    public ResponseEntity<ErrorResponse> handleUserNotVerified(UserNotVerifiedException ex) {
        return buildErrorResponse(ErrorCode.ACCOUNT_NOT_VERIFIED, ex);
    }

    @ExceptionHandler(UserAlreadyVerifiedException.class)
    public ResponseEntity<ErrorResponse> handleUserAlreadyVerified(UserAlreadyVerifiedException ex) {
        return buildErrorResponse(ErrorCode.ACCOUNT_VERIFIED, ex);
    }

    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleResourceAlreadyExists(ResourceAlreadyExistsException ex) {
        return buildErrorResponse(ErrorCode.RESOURCE_ALREADY_EXISTS, ex);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        return buildErrorResponse(ErrorCode.RESOURCE_NOT_FOUND, ex);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        return buildErrorResponse(ErrorCode.DATA_CONFLICT, ex);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(IllegalStateException ex) {
        return buildErrorResponse(ErrorCode.INTERNAL_SERVER_ERROR, ex);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return buildErrorResponse(ErrorCode.INVALID_ARGUMENT, ex);
    }

    @ExceptionHandler(EmailSendException.class)
    public ResponseEntity<ErrorResponse> handleEmailSend(EmailSendException ex) {
        return buildErrorResponse(ErrorCode.EMAIL_SEND_FAILED, ex);
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ErrorResponse> handleInvalidPassword(InvalidPasswordException ex) {
        return buildErrorResponse(ErrorCode.INVALID_ARGUMENT, ex);
    }

    @ExceptionHandler(InvalidEmailException.class)
    public ResponseEntity<ErrorResponse> handleInvalidEmail(InvalidEmailException ex) {
        return buildErrorResponse(ErrorCode.INVALID_ARGUMENT, ex);
    }

    @ExceptionHandler(InvalidImageException.class)
    public ResponseEntity<ErrorResponse> handleInvalidImage(InvalidImageException ex) {
        return buildErrorResponse(ErrorCode.VALIDATION_FAILED, ex);
    }

    @ExceptionHandler(ImageProcessingException.class)
    public ResponseEntity<ErrorResponse> handleImageProcessing(ImageProcessingException ex) {
        return buildErrorResponse(ErrorCode.IMAGE_PROCESSING_FAILED, ex);
    }

    @ExceptionHandler(ImageStorageException.class)
    public ResponseEntity<ErrorResponse> handleImage(ImageStorageException ex) {
        return buildErrorResponse(ErrorCode.IMAGE_STORAGE_FAILED, ex);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex) {
        return buildErrorResponse(ErrorCode.CONTENT_TOO_LARGE, ex);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        return buildErrorResponse(ErrorCode.INVALID_REQUEST, null);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLockingFailure(ObjectOptimisticLockingFailureException ex) {
        return buildErrorResponse(ErrorCode.DATA_CONFLICT, ex);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex
                .getBindingResult()
                .getAllErrors()
                .stream()
                .collect(Collectors.toMap(
                        error -> error instanceof FieldError fieldError
                                ? fieldError.getField()
                                : error.getObjectName(),
                        error -> {
                            if (error instanceof FieldError fieldError && fieldError.isBindingFailure()) {
                                return "Invalid value '" + fieldError.getRejectedValue() + "'";
                            }
                            return error.getDefaultMessage() != null
                                    ? error.getDefaultMessage()
                                    : "Invalid value";
                        },
                        (existing, replacement) -> existing + ", " + replacement,
                        LinkedHashMap::new
                ));

        return buildErrorResponse(ErrorCode.VALIDATION_FAILED, errors, null);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, String> errors = ex
                .getConstraintViolations()
                .stream()
                .collect(Collectors.toMap(
                        violation -> {
                            String path = violation.getPropertyPath().toString();
                            int lastDotIndex = path.lastIndexOf('.');
                            return lastDotIndex != -1 ? path.substring(lastDotIndex + 1) : path;
                        },
                        ConstraintViolation::getMessage,
                        (existing, replacement) -> existing + ", " + replacement,
                        LinkedHashMap::new
                ));

        return buildErrorResponse(ErrorCode.VALIDATION_FAILED, errors, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        return buildErrorResponse(ErrorCode.INTERNAL_SERVER_ERROR, ex);
    }

    private ResponseEntity<ErrorResponse> buildErrorResponse(ErrorCode errorCode, Exception exception) {
        return buildErrorResponse(errorCode, null, exception);
    }

    private ResponseEntity<ErrorResponse> buildErrorResponse(
            ErrorCode errorCode,
            Map<String, String> validationErrors,
            Exception exception) {

        log.error("Exception caught: {}, {}", errorCode.name(), errorCode.getCode(), exception);

        HttpStatus status = errorCode.getStatus();

        ErrorResponse response = ErrorResponse.builder()
                .errorCode(errorCode.getCode())
                .statusCode(status.value())
                .statusName(status.name())
                .errorMessage(errorCode.getMessage())
                .validationErrors(validationErrors)
                .details(exception != null ? exception.getMessage() : "Validation failed")
                .timestamp(Instant.now(clock))
                .build();

        return ResponseEntity
                .status(status)
                .body(response);
    }
}
