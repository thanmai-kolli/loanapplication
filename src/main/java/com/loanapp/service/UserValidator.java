package com.loanapp.service;

import com.loanapp.exception.DuplicateEmailException;
import com.loanapp.exception.StaleUserException;
import com.loanapp.model.User;
import com.loanapp.repository.UserRepository;
import org.springframework.stereotype.Component;

/**
 * Checks the rules that need the database, before anything is saved.
 * The simple field rules (required, email format, 6-digit pincode) are already checked by
 * the annotations on the request records.
 */
@Component
public class UserValidator {

    private final UserRepository repository;

    public UserValidator(UserRepository repository) {
        this.repository = repository;
    }

    public void validateNew(String email) {
        String normalized = User.normalizeEmail(email);
        if (repository.existsByEmail(normalized)) {
            throw new DuplicateEmailException(normalized);
        }
    }

    public void validateUpdate(User user, Long sentVersion, String newEmail) {
        if (!sentVersion.equals(user.getVersion())) {
            throw new StaleUserException(user.getId(), sentVersion, user.getVersion());
        }
        String normalized = User.normalizeEmail(newEmail);
        if (repository.existsByEmailAndIdNot(normalized, user.getId())) {
            throw new DuplicateEmailException(normalized);
        }
    }
}
