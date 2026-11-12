package com.loanapp.dto;

import com.loanapp.model.Address;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The address part of a request and a response. Nested inside CreateUserRequest,
 * so its annotations are checked too (because of @Valid on the field there).
 */
public record AddressDto(
        @NotBlank(message = "is required")
        @Size(max = 200, message = "must be at most 200 characters")
        String line,

        @NotBlank(message = "is required")
        @Size(max = 60, message = "must be at most 60 characters")
        String city,

        @NotBlank(message = "is required")
        @Size(max = 60, message = "must be at most 60 characters")
        String state,

        @NotBlank(message = "is required")
        @Pattern(regexp = "\\d{6}", message = "must be 6 digits")
        String pincode) {

    public Address toAddress() {
        return new Address(line, city, state, pincode);
    }

    public static AddressDto from(Address address) {
        return new AddressDto(address.getLine(), address.getCity(), address.getState(), address.getPincode());
    }
}
