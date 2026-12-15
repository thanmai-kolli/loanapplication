package com.loanapp.userclient;

/**
 * user-service couldn't be reached (not running, timeout) or answered with an error.
 * Becomes 503 Service Unavailable, not a 500 with a stack trace.
 */
public class UserServiceUnavailableException extends RuntimeException {

    public UserServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
