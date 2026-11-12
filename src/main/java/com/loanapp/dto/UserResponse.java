package com.loanapp.dto;

import com.loanapp.model.User;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// What the API sends back for one user. The entity itself is never returned.
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        BigDecimal monthlyIncome,
        AddressDto address,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long version) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getMonthlyIncome(),
                AddressDto.from(user.getAddress()),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getVersion());
    }
}
