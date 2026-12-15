package com.loanapp.loanapplication;

import java.math.BigDecimal;

// The result of LoanApprovalService: approved or rejected, the monthly EMI, and why.
public record LoanDecision(LoanStatus status, BigDecimal monthlyEmi, String reason) {
}
