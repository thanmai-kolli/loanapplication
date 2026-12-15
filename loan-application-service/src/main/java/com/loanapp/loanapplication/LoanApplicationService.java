package com.loanapp.loanapplication;

import com.loanapp.userclient.UserLookup;
import com.loanapp.userclient.UserSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service: one use case per method. It loads what it needs, asks the domain service
 * for a decision, and saves the result.
 *
 * It asks about users only through UserLookup. In the modular monolith that was answered by the
 * user module in the same app; now RestUserLookup answers it by calling user-service.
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

    // Not @Transactional on purpose: findUser is now an HTTP call that can take seconds, and a
    // transaction would hold a database connection the whole time. save() runs in its own short
    // transaction (Spring Data repository methods are transactional).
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
