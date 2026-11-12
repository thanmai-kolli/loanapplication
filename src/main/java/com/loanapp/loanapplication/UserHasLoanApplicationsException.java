package com.loanapp.loanapplication;

public class UserHasLoanApplicationsException extends RuntimeException {

    public UserHasLoanApplicationsException(long userId) {
        super("User #" + userId + " has loan applications and cannot be deleted");
    }
}
