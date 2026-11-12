package com.loanapp.user;

import java.math.BigDecimal;

/**
 * The few user details other modules need, as an immutable record.
 * Not the User entity: other modules can't change a user or depend on how users are stored.
 */
public record UserSummary(Long id, String fullName, BigDecimal monthlyIncome) {
}
