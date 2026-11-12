package com.loanapp.user.internal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * The JSON body of POST /api/users. The annotations are checked by @Valid in the controller,
 * before any of our code runs. A failure becomes 400 with one message per field.
 */
public record CreateUserRequest(
        @NotBlank(message = "is required")
        @Size(max = 100, message = "must be at most 100 characters")
        String fullName,

        @NotBlank(message = "is required")
        @Email(message = "must be a valid email address")
        @Size(max = 150, message = "must be at most 150 characters")
        String email,

        @NotBlank(message = "is required")
        @Pattern(regexp = "[6-9]\\d{9}", message = "must be a 10-digit mobile number starting with 6, 7, 8 or 9")
        String phone,

        @NotNull(message = "is required")
        @PositiveOrZero(message = "cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "must have at most 10 digits and 2 decimals")
        BigDecimal monthlyIncome,

        // @Valid makes Bean Validation also check the fields inside the address.
        @NotNull(message = "is required")
        @Valid
        AddressDto address) {
}
