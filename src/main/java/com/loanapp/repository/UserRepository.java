package com.loanapp.repository;

import com.loanapp.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Talks to the "users" table. Spring Data JPA writes the implementation at startup.
 * JpaRepository already gives save, findById, findAll (with paging), deleteById, count ...
 */
public interface UserRepository extends JpaRepository<User, Long> {

    // Derived query: SELECT count(*) > 0 FROM users WHERE email = ?
    boolean existsByEmail(String email);

    // The same, but ignoring one user (used when that user changes their own details).
    boolean existsByEmailAndIdNot(String email, Long id);
}
