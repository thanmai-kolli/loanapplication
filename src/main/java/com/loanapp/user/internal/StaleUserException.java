package com.loanapp.user.internal;

// The client sent an old version: someone changed the user after the client read it. Becomes 409.
public class StaleUserException extends RuntimeException {

    public StaleUserException(long userId, long sentVersion, long currentVersion) {
        super("User #" + userId + " was changed by someone else: you sent version " + sentVersion
                + " but the current version is " + currentVersion + ". Read it again and retry.");
    }
}
