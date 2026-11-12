package com.loanapp.user.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * An embeddable: a small value object with no table and no id of its own.
 * Its fields are stored as columns of the owner's table (users.address_line, users.city ...).
 * Groups the address fields together and could be reused by other entities later.
 */
@Embeddable
public class Address {

    @Column(name = "address_line", nullable = false, length = 200)
    private String line;

    @Column(nullable = false, length = 60)
    private String city;

    @Column(nullable = false, length = 60)
    private String state;

    @Column(nullable = false, length = 6)
    private String pincode;

    // For JPA only.
    protected Address() {
    }

    public Address(String line, String city, String state, String pincode) {
        this.line = line.trim();
        this.city = city.trim();
        this.state = state.trim();
        this.pincode = pincode.trim();
    }

    public String getLine() {
        return line;
    }

    public String getCity() {
        return city;
    }

    public String getState() {
        return state;
    }

    public String getPincode() {
        return pincode;
    }
}
