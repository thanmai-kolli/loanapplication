package com.loanapp.loanapplication;

import com.loanapp.user.UserDeletingEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Stops a user from being deleted while they have loan applications.
 *
 * The user module publishes UserDeletingEvent before deleting; this listener runs in the same
 * thread and transaction. Throwing here cancels the delete (the transaction rolls back) and the
 * client gets 409. The user module never imports anything from this module.
 */
@Component
public class UserDeletionGuard {

    private final LoanApplicationRepository repository;

    public UserDeletionGuard(LoanApplicationRepository repository) {
        this.repository = repository;
    }

    @EventListener
    public void onUserDeleting(UserDeletingEvent event) {
        if (repository.existsByUserId(event.userId())) {
            throw new UserHasLoanApplicationsException(event.userId());
        }
    }
}
