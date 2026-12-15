package com.loanapp.userclient;

import com.loanapp.common.Problems;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class UserClientExceptionHandler {

    @ExceptionHandler(UserServiceUnavailableException.class)
    public ProblemDetail handleUnavailable(UserServiceUnavailableException e) {
        return Problems.of(HttpStatus.SERVICE_UNAVAILABLE, "User service unavailable", e.getMessage());
    }
}
