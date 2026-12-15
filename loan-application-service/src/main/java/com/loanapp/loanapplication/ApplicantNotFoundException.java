package com.loanapp.loanapplication;

// The userId in a loan application doesn't match any user. The loan module's own exception,
// so it doesn't depend on the user module's internal UserNotFoundException.
public class ApplicantNotFoundException extends RuntimeException {

    public ApplicantNotFoundException(long userId) {
        super("No user found with ID " + userId);
    }
}
