package com.livetracking.auth.config;

import com.livetracking.auth.login.InvalidCredentialsException;
import com.livetracking.auth.user.EmailTakenException;
import com.livetracking.contracts.api.auth.LoginRequest;
import com.livetracking.contracts.common.ErrorResponse;
import com.livetracking.contracts.internal.CreateUserRequest;
import java.lang.reflect.Type;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/**
 * Turns auth-service exceptions into the shared {@link ErrorResponse} body, and trims the e-mail of incoming
 * {@link LoginRequest} and {@link CreateUserRequest} bodies before they are validated or used. It applies to every
 * controller of the service.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends RequestBodyAdviceAdapter {

    /** Creates the advice; Spring instantiates it, it holds no state. */
    public GlobalExceptionHandler() {}

    /**
     * Selects the request bodies this advice post-processes.
     *
     * @param methodParameter the controller parameter being read
     * @param targetType      the type the body is converted to
     * @param converterType   the converter selected to read the body
     * @return true for {@link LoginRequest} and {@link CreateUserRequest}, false for any other body
     */
    @Override
    public boolean supports(
            MethodParameter methodParameter, Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
        return targetType.equals(LoginRequest.class) || targetType.equals(CreateUserRequest.class);
    }

    /**
     * Trims surrounding whitespace from the e-mail so that a stray space does not make a login fail or an address look
     * different. A body with a null e-mail is returned unchanged (validation rejects it afterwards).
     *
     * @param body          the converted request body
     * @param inputMessage  the raw HTTP request
     * @param parameter     the controller parameter being read
     * @param targetType    the type the body was converted to
     * @param converterType the converter that read the body
     * @return a copy of the request with a trimmed e-mail, or the same body when it needs no change
     */
    @Override
    public Object afterBodyRead(
            Object body,
            HttpInputMessage inputMessage,
            MethodParameter parameter,
            Type targetType,
            Class<? extends HttpMessageConverter<?>> converterType) {
        if (body instanceof LoginRequest req && req.email() != null) {
            return new LoginRequest(req.email().trim(), req.password());
        }
        if (body instanceof CreateUserRequest req && req.email() != null) {
            return new CreateUserRequest(req.email().trim(), req.password(), req.role());
        }
        return body;
    }

    /**
     * Answers 401 when the e-mail is unknown or the password is wrong (one message for both, so accounts cannot be probed).
     *
     * @param ex the exception thrown by the login
     * @return a 401 response with the exception message
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponse(HttpStatus.UNAUTHORIZED.value(), ex.getMessage()));
    }

    /**
     * Answers 409 when a login with that e-mail already exists.
     *
     * @param ex the exception thrown when creating a user
     * @return a 409 response with the exception message
     */
    @ExceptionHandler(EmailTakenException.class)
    public ResponseEntity<ErrorResponse> handleEmailTaken(EmailTakenException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage()));
    }

    /**
     * Answers 400 when a request body fails validation, reporting only the first failing field.
     *
     * @param ex the validation failure raised by Spring for a {@code @Valid} body
     * @return a 400 response whose message is {@code field: constraint message}, or {@code Invalid request.} when there
     *         is no field error
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage() != null
                        ? error.getField() + ": " + error.getDefaultMessage()
                        : "Invalid value for " + error.getField() + ".")
                .orElse("Invalid request.");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message));
    }
}
