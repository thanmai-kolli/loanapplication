package com.loanapp.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * User management. The controller calls this class; this class calls the validator and the
 * repository. Each public method is one database transaction.
 *
 * Other services (loan-application-service) don't call this class: they call the REST API,
 * GET /api/users/{id}.
 */
@Service
public class UserService {

    private final UserRepository repository;
    private final UserValidator validator;

    public UserService(UserRepository repository, UserValidator validator) {
        this.repository = repository;
        this.validator = validator;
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
        // In the modular monolith a UserDeletingEvent let the loan module refuse this delete.
        // Spring events don't cross apps, so that check is gone here (see the vault notes, step 3).
        repository.delete(user);
    }
}
