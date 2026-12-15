package com.loanapp.loanapplication;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Domain service: the loan approval rule, and nothing else.
 *
 * It needs the user's income and the loan's amount and tenure, so it doesn't belong inside either
 * entity. It has no repository, no transaction and no HTTP code: inputs in, decision out.
 * That makes it easy to test with plain JUnit (LoanApprovalServiceTest).
 *
 * Rules, checked in this order:
 *   1. no monthly income                         -> REJECTED
 *   2. amount more than 40 x monthly income      -> REJECTED
 *   3. EMI more than 50% of monthly income       -> REJECTED
 *   4. otherwise                                 -> APPROVED
 */
@Service
public class LoanApprovalService {

    public static final BigDecimal ANNUAL_INTEREST_RATE = new BigDecimal("10.50");
    static final int MAX_TIMES_INCOME = 40;
    static final BigDecimal MAX_EMI_SHARE_OF_INCOME = new BigDecimal("0.50");

    // DECIMAL128 = 34 significant digits, plenty for (1 + r)^360.
    private static final MathContext MATH = MathContext.DECIMAL128;
    // 10.50 / 12 / 100 = 0.00875 per month
    private static final BigDecimal MONTHLY_RATE = ANNUAL_INTEREST_RATE.divide(new BigDecimal("1200"), MATH);
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public LoanDecision decide(BigDecimal monthlyIncome, BigDecimal amount, int tenureMonths) {
        BigDecimal emi = monthlyEmi(amount, tenureMonths);

        if (monthlyIncome.signum() <= 0) {
            return new LoanDecision(LoanStatus.REJECTED, emi, "No monthly income");
        }
        if (amount.compareTo(monthlyIncome.multiply(BigDecimal.valueOf(MAX_TIMES_INCOME))) > 0) {
            return new LoanDecision(LoanStatus.REJECTED, emi, "Amount " + amount.toPlainString()
                    + " is more than " + MAX_TIMES_INCOME + " times the monthly income ("
                    + monthlyIncome.toPlainString() + ")");
        }

        BigDecimal percentOfIncome = emi.multiply(HUNDRED).divide(monthlyIncome, 1, RoundingMode.HALF_UP);
        if (emi.compareTo(monthlyIncome.multiply(MAX_EMI_SHARE_OF_INCOME)) > 0) {
            return new LoanDecision(LoanStatus.REJECTED, emi, "EMI of " + emi.toPlainString() + " is "
                    + percentOfIncome.toPlainString() + "% of the monthly income, more than the 50% limit");
        }
        return new LoanDecision(LoanStatus.APPROVED, emi, "EMI of " + emi.toPlainString() + " is "
                + percentOfIncome.toPlainString() + "% of the monthly income");
    }

    /**
     * Equal monthly instalment: EMI = P x r x (1 + r)^n / ((1 + r)^n - 1),
     * with P = amount, r = monthly interest rate, n = number of months. Rounded to paise.
     */
    public BigDecimal monthlyEmi(BigDecimal amount, int tenureMonths) {
        BigDecimal growth = BigDecimal.ONE.add(MONTHLY_RATE).pow(tenureMonths, MATH);
        return amount.multiply(MONTHLY_RATE)
                .multiply(growth)
                .divide(growth.subtract(BigDecimal.ONE), MATH)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
