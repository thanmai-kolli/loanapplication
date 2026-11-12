package com.loanapp.loanapplication;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Plain JUnit: the domain service is just Java, so no Spring, no mocks and no database.
 * The examples match the table in the vault note "LoanApplication Domain and Approval Rules".
 */
class LoanApprovalServiceTest {

    private static final BigDecimal INCOME = new BigDecimal("50000");

    private final LoanApprovalService service = new LoanApprovalService();

    @Test
    void emiFollowsTheStandardFormula() {
        // 10 lakh at 10.5% for 5 years: about 21,494 per month (any bank EMI calculator agrees).
        assertThat(service.monthlyEmi(new BigDecimal("1000000"), 60))
                .isCloseTo(new BigDecimal("21493.90"), within(new BigDecimal("0.05")));
        assertThat(service.monthlyEmi(new BigDecimal("1000000"), 60).scale()).isEqualTo(2);
    }

    @Test
    void aLoanWhoseEmiIsUnderHalfTheIncomeIsApproved() {
        LoanDecision decision = service.decide(INCOME, new BigDecimal("1000000"), 60);

        assertThat(decision.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(decision.reason()).contains("43.0% of the monthly income");
    }

    @Test
    void anAmountAboveFortyTimesTheIncomeIsRejected() {
        LoanDecision decision = service.decide(INCOME, new BigDecimal("2500000"), 60);

        assertThat(decision.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(decision.reason()).contains("more than 40 times the monthly income");
    }

    @Test
    void exactlyFortyTimesTheIncomeIsAllowed() {
        // 20 lakh = 40 x 50,000; over 30 years the EMI is about 36.6% of the income.
        LoanDecision decision = service.decide(INCOME, new BigDecimal("2000000"), 360);

        assertThat(decision.status()).isEqualTo(LoanStatus.APPROVED);
    }

    @Test
    void anEmiAboveHalfTheIncomeIsRejected() {
        // 15 lakh is only 30 x income, but over 3 years the EMI is about 48,754: 97.5% of the income.
        LoanDecision decision = service.decide(INCOME, new BigDecimal("1500000"), 36);

        assertThat(decision.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(decision.reason()).contains("more than the 50% limit");
    }

    @Test
    void aLongerTenureLowersTheEmiAndCanTurnARejectionIntoAnApproval() {
        LoanDecision decision = service.decide(INCOME, new BigDecimal("1800000"), 360);

        assertThat(decision.status()).isEqualTo(LoanStatus.APPROVED);
        assertThat(decision.monthlyEmi()).isCloseTo(new BigDecimal("16465.32"), within(new BigDecimal("0.05")));
    }

    @Test
    void someoneWithoutIncomeIsRejected() {
        LoanDecision decision = service.decide(BigDecimal.ZERO, new BigDecimal("10000"), 12);

        assertThat(decision.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(decision.reason()).isEqualTo("No monthly income");
    }
}
