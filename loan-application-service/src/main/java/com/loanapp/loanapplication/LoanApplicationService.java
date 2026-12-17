package com.loanapp.loanapplication;

import com.loanapp.events.LoanEventPublisher;
import com.loanapp.events.LoanStatusChangedEvent;
import com.loanapp.userclient.UserLookup;
import com.loanapp.userclient.UserSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Application service: one use case per method. It loads what it needs, asks the domain service
 * for a decision, saves the result and announces it.
 *
 * It asks about users only through UserLookup. In the modular monolith that was answered by the
 * user module in the same app; now RestUserLookup answers it by calling user-service.
 * It announces decisions only through LoanEventPublisher; KafkaLoanEventPublisher sends them to Kafka.
 */
@Service
public class LoanApplicationService {

    private final LoanApplicationRepository repository;
    private final LoanApprovalService approvalService;
    private final UserLookup userLookup;
    private final LoanEventPublisher eventPublisher;

    public LoanApplicationService(LoanApplicationRepository repository, LoanApprovalService approvalService,
                                  UserLookup userLookup, LoanEventPublisher eventPublisher) {
        this.repository = repository;
        this.approvalService = approvalService;
        this.userLookup = userLookup;
        this.eventPublisher = eventPublisher;
    }

    // Not @Transactional on purpose: findUser is now an HTTP call that can take seconds, and a
    // transaction would hold a database connection the whole time. save() runs in its own short
    // transaction (Spring Data repository methods are transactional).
    public LoanApplication apply(CreateLoanApplicationRequest request) {
        UserSummary applicant = userLookup.findUser(request.userId())
                .orElseThrow(() -> new ApplicantNotFoundException(request.userId()));

        LoanDecision decision = approvalService.decide(applicant.monthlyIncome(), request.amount(),
                request.tenureMonths());

        LoanApplication saved = repository.save(new LoanApplication(applicant.id(), request.amount(),
                request.tenureMonths(), request.purpose(), LoanApprovalService.ANNUAL_INTEREST_RATE, decision));

        // Published only after the save succeeded, so an event always points to a stored application.
        eventPublisher.publish(statusChanged(saved, applicant.fullName()));
        return saved;
    }

    private static LoanStatusChangedEvent statusChanged(LoanApplication application, String applicantName) {
        return new LoanStatusChangedEvent(
                UUID.randomUUID().toString(),
                application.getId(),
                application.getUserId(),
                applicantName,
                application.getStatus().name(),
                application.getAmount(),
                application.getTenureMonths(),
                application.getPurpose().name(),
                application.getMonthlyEmi(),
                application.getDecisionReason(),
                Instant.now());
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
