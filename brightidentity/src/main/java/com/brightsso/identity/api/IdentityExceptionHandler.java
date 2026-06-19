package com.brightsso.identity.api;

import com.brightsso.identity.exception.IdentityException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.brightsso.identity.api")
public class IdentityExceptionHandler {

    @ExceptionHandler(IdentityException.class)
    public ProblemDetail handleIdentityException(IdentityException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                mapStatus(exception),
                exception.getMessage()
        );
        problem.setTitle(exception.getErrorCode());
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationException(MethodArgumentNotValidException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Request validation failed"
        );
        problem.setTitle("VALIDATION_ERROR");
        return problem;
    }

    private HttpStatus mapStatus(IdentityException exception) {
        return switch (exception.getErrorCode()) {
            case "USER_NOT_FOUND", "ROLE_NOT_FOUND", "TENANT_NOT_FOUND", "PERMISSION_NOT_FOUND" ->
                    HttpStatus.NOT_FOUND;
            case "DUPLICATE_USER", "DUPLICATE_ROLE" -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_REQUEST;
        };
    }
}
