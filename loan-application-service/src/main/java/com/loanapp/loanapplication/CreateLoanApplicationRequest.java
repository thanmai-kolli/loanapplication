package com.loanapp.loanapplication;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

// The JSON body of POST /api/loan-applications.
public record CreateLoanApplicationRequest(
        @NotNull(message = "is required")
        @Positive(message = "must be a positive user id")
        Long userId,

        @NotNull(message = "is required")
        @DecimalMin(value = "10000", message = "must be at least 10000")
        @DecimalMax(value = "10000000", message = "must be at most 10000000")
        @Digits(integer = 8, fraction = 2, message = "can have at most 2 decimals")
        BigDecimal amount,

        @NotNull(message = "is required")
        @Min(value = 6, message = "must be at least 6 months")
        @Max(value = 360, message = "must be at most 360 months")
        Integer tenureMonths,

        @NotNull(message = "is required: HOME, CAR, EDUCATION or PERSONAL")
        LoanPurpose purpose) {
}
