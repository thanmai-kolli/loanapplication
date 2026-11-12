package com.loanapp.user.internal;

import com.loanapp.user.UserDeletingEvent;
import com.loanapp.user.UserLookup;
import com.loanapp.user.UserSummary;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * User management. The controller calls this class; this class calls the validator and the
 * repository. Each public method is one database transaction.
 *
 * It also implements UserLookup, the user module's public API: other modules (the loan module)
 * inject UserLookup, never this class, so they can't reach the User entity or the repository.
 */
@Service
public class UserService implements UserLookup {

    private final UserRepository repository;
    private final UserValidator validator;
    private final ApplicationEventPublisher events;

    public UserService(UserRepository repository, UserValidator validator, ApplicationEventPublisher events) {
        this.repository = repository;
        this.validator = validator;
        this.events = events;
    }

    @Transactional
    public User createUser(CreateUserRequest request) {
        validator.validateNew(request.email());
        User user = new User(request.fullName(), request.email(), request.phone(),
                request.monthlyIncome(), request.address().toAddress());
        // saveAndFlush runs the INSERT now, so a database error (the unique email) happens here.
        return repository.saveAndFlush(user);
    }

    @Transactional(readOnly = true)
    public User getUserById(long id) {
        return repository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<User> listUsers(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional
    public User updateUser(long id, UpdateUserRequest request) {
        User user = getUserById(id);
        validator.validateUpdate(user, request.version(), request.email());
        user.changeDetails(request.fullName(), request.email(), request.phone(),
                request.monthlyIncome(), request.address().toAddress());
        // The @Version check runs with this UPDATE.
        return repository.saveAndFlush(user);
    }

    @Transactional
    public void deleteUser(long id) {
        User user = getUserById(id);   // 404 if it doesn't exist
        // Tell other modules first. The loan module refuses (throws) if this user has loan
        // applications; the exception rolls this transaction back, so nothing is deleted.
        // The user module doesn't know the loan module exists: it only publishes an event.
        events.publishEvent(new UserDeletingEvent(id));
        repository.delete(user);
    }

    // ----- UserLookup: the part other modules may use -----

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findUser(long userId) {
        return repository.findById(userId)
                .map(user -> new UserSummary(user.getId(), user.getFullName(), user.getMonthlyIncome()));
    }
}
