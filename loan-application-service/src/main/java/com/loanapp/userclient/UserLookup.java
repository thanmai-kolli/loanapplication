package com.loanapp.userclient;

import java.util.Optional;

/**
 * What the loan service needs to know about users: the same interface the loan module used in the
 * modular monolith. There it was implemented by the user module's UserService; here it is
 * implemented by RestUserLookup, which calls user-service over HTTP.
 * LoanApplicationService only knows this interface, so its logic didn't change in the split.
 */
public interface UserLookup {

    /**
     * @return the user, or empty if user-service says 404
     * @throws UserServiceUnavailableException if user-service can't be reached or fails
     */
    Optional<UserSummary> findUser(long userId);
}
