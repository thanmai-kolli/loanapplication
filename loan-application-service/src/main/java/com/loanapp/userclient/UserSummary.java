package com.loanapp.userclient;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * The few user details the loan service needs, read from user-service's JSON
 * (GET /api/users/{id}). That JSON has more fields (email, address, ...): ignoreUnknown skips them,
 * so user-service can add fields without breaking this service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserSummary(Long id, String fullName, BigDecimal monthlyIncome) {
}
