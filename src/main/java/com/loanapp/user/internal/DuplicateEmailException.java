package com.loanapp.user.internal;

// Another user already has this email. Becomes 409 Conflict.
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String email) {
        super("A user with email " + email + " already exists");
    }
}
