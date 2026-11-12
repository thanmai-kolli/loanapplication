package com.loanapp.loanapplication;

import com.loanapp.common.Problems;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// The loan module's own errors.
@RestControllerAdvice
public class LoanExceptionHandler {

    @ExceptionHandler(LoanApplicationNotFoundException.class)
    public ProblemDetail handleNotFound(LoanApplicationNotFoundException e) {
        return Problems.of(HttpStatus.NOT_FOUND, "Loan application not found", e.getMessage());
    }

    @ExceptionHandler(ApplicantNotFoundException.class)
    public ProblemDetail handleApplicantNotFound(ApplicantNotFoundException e) {
        return Problems.of(HttpStatus.NOT_FOUND, "User not found", e.getMessage());
    }

    @ExceptionHandler(UserHasLoanApplicationsException.class)
    public ProblemDetail handleUserHasLoans(UserHasLoanApplicationsException e) {
        return Problems.of(HttpStatus.CONFLICT, "User has loan applications", e.getMessage());
    }
}
