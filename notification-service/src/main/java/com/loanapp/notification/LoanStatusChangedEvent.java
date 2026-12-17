package com.loanapp.notification;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * The message on the topic loan-status-changed, as this service reads it.
 *
 * This is notification-service's OWN copy, not a class shared with loan-application-service:
 * services share only the JSON format, never Java classes. ignoreUnknown = true means a new field
 * added by the producer later doesn't break this consumer (tolerant reader).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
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
