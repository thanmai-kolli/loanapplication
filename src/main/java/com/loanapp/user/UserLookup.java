package com.loanapp.user;

import java.util.Optional;

/**
 * The user module's public API: the ONLY way another module may ask about users.
 *
 * Everything in com.loanapp.user.internal (the entity, repository, service, controller) is private
 * to the user module; ModularityTests fails the build if another module uses it.
 * Implemented by UserService today; in the microservice version it will be implemented by a
 * REST client that calls user-service, and the loan code won't notice the difference.
 */
public interface UserLookup {

    Optional<UserSummary> findUser(long userId);
}
