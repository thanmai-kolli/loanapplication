package com.loanapp.loanapplication;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    // WHERE user_id = ?  (uses the idx_loan_applications_user_id index)
    Page<LoanApplication> findByUserId(Long userId, Pageable pageable);

    boolean existsByUserId(Long userId);
}
