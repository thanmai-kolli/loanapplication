package com.loanapp.user.internal;

// Unchecked: any request might hit it; GlobalExceptionHandler turns it into 404.
public class UserNotFoundException extends RuntimeException {

    private final long userId;

    public UserNotFoundException(long userId) {
        super("No user found with ID " + userId);
        this.userId = userId;
    }

    public long getUserId() {
        return userId;
    }
}
