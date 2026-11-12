package com.loanapp.user.internal;

import com.loanapp.common.Problems;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// The user module's own errors. General errors (bad JSON, validation) are in CommonExceptionHandler.
@RestControllerAdvice
public class UserExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail handleNotFound(UserNotFoundException e) {
        return Problems.of(HttpStatus.NOT_FOUND, "User not found", e.getMessage());
    }

    @ExceptionHandler(DuplicateEmailException.class)
    public ProblemDetail handleDuplicateEmail(DuplicateEmailException e) {
        return Problems.of(HttpStatus.CONFLICT, "Duplicate email", e.getMessage());
    }

    @ExceptionHandler(StaleUserException.class)
    public ProblemDetail handleStale(StaleUserException e) {
        return Problems.of(HttpStatus.CONFLICT, "User was changed by someone else", e.getMessage());
    }
}
