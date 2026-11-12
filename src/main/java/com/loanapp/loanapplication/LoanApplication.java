package com.loanapp.loanapplication;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One loan application and its decision. Stored in the table "loan_applications".
 *
 * userId is a plain number, not @ManyToOne User: the loan module doesn't know the User entity,
 * and later, when users move to their own service and database, a join would be impossible anyway.
 * No setters: an application is decided once and never changed.
 */
@Entity
@Table(name = "loan_applications",
        indexes = @Index(name = "idx_loan_applications_user_id", columnList = "user_id"))
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanPurpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status;

    // The rate used for this decision, kept even if the rate changes later.
    @Column(name = "annual_interest_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal annualInterestRate;

    @Column(name = "monthly_emi", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyEmi;

    @Column(name = "decision_reason", nullable = false, length = 300)
    private String decisionReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // For JPA only.
    protected LoanApplication() {
    }

    public LoanApplication(Long userId, BigDecimal amount, int tenureMonths, LoanPurpose purpose,
                           BigDecimal annualInterestRate, LoanDecision decision) {
        this.userId = userId;
        this.amount = amount;
        this.tenureMonths = tenureMonths;
        this.purpose = purpose;
        this.annualInterestRate = annualInterestRate;
        this.status = decision.status();
        this.monthlyEmi = decision.monthlyEmi();
        this.decisionReason = decision.reason();
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public int getTenureMonths() {
        return tenureMonths;
    }

    public LoanPurpose getPurpose() {
        return purpose;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public BigDecimal getAnnualInterestRate() {
        return annualInterestRate;
    }

    public BigDecimal getMonthlyEmi() {
        return monthlyEmi;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
