package com.loanapp.events;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Published to Kafka when a loan application gets its status (APPROVED or REJECTED).
 *
 * It carries everything a consumer needs (name, amount, EMI, reason), so notification-service
 * never has to call back into this service or user-service.
 * eventId is unique per event: consumers use it to ignore a message they get twice.
 * Plain types only (String for status and purpose), so the JSON doesn't depend on our enums.
 */
public record LoanStatusChangedEvent(
        String eventId,
        Long loanApplicationId,
        Long userId,
        String applicantName,
        String status,
        BigDecimal amount,
        int tenureMonths,
        String purpose,
        BigDecimal monthlyEmi,
        String reason,
        Instant occurredAt) {
}
