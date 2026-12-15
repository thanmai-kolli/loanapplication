package com.loanapp.loanapplication;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// What the API sends back for one loan application.
public record LoanApplicationResponse(
        Long id,
        Long userId,
        BigDecimal amount,
        int tenureMonths,
        LoanPurpose purpose,
        LoanStatus status,
        BigDecimal annualInterestRate,
        BigDecimal monthlyEmi,
        String decisionReason,
        LocalDateTime createdAt) {

    public static LoanApplicationResponse from(LoanApplication application) {
        return new LoanApplicationResponse(
                application.getId(),
                application.getUserId(),
                application.getAmount(),
                application.getTenureMonths(),
                application.getPurpose(),
                application.getStatus(),
                application.getAnnualInterestRate(),
                application.getMonthlyEmi(),
                application.getDecisionReason(),
                application.getCreatedAt());
    }
}
