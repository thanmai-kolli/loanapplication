package com.loanapp.loanapplication;

import com.loanapp.user.UserLookup;
import com.loanapp.user.UserSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service: one use case per method. It loads what it needs, asks the domain service
 * for a decision, and saves the result in one transaction.
 *
 * It talks to the user module only through UserLookup (its public API), never through the User
 * entity or UserRepository.
 */
@Service
public class LoanApplicationService {

    private final LoanApplicationRepository repository;
    private final LoanApprovalService approvalService;
    private final UserLookup userLookup;

    public LoanApplicationService(LoanApplicationRepository repository, LoanApprovalService approvalService,
                                  UserLookup userLookup) {
        this.repository = repository;
        this.approvalService = approvalService;
        this.userLookup = userLookup;
    }

    @Transactional
    public LoanApplication apply(CreateLoanApplicationRequest request) {
        UserSummary applicant = userLookup.findUser(request.userId())
                .orElseThrow(() -> new ApplicantNotFoundException(request.userId()));

        LoanDecision decision = approvalService.decide(applicant.monthlyIncome(), request.amount(),
                request.tenureMonths());

        return repository.save(new LoanApplication(applicant.id(), request.amount(), request.tenureMonths(),
                request.purpose(), LoanApprovalService.ANNUAL_INTEREST_RATE, decision));
    }

    @Transactional(readOnly = true)
    public LoanApplication getById(long id) {
        return repository.findById(id).orElseThrow(() -> new LoanApplicationNotFoundException(id));
    }

    // All applications, or only one user's when userId is given.
    @Transactional(readOnly = true)
    public Page<LoanApplication> list(Long userId, Pageable pageable) {
        return userId == null ? repository.findAll(pageable) : repository.findByUserId(userId, pageable);
    }
}
