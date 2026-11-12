package com.loanapp.user.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A customer who can apply for loans. Stored in the MySQL table "users"
 * ("user" is a reserved word in some databases, so the plural is safer).
 */
@Entity
@Table(name = "users",
        uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    // Always stored in lower case, so "Asha@Mail.com" and "asha@mail.com" are the same user.
    @Column(nullable = false, length = 150)
    private String email;

    @Column(nullable = false, length = 10)
    private String phone;

    // BigDecimal, not double: money must be exact. DECIMAL(12,2) in MySQL.
    @Column(name = "monthly_income", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyIncome;

    @Embedded
    private Address address;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // Optimistic locking, as in QueueDesk: an update with an old version is refused.
    @Version
    private Long version;

    // For JPA only.
    protected User() {
    }

    public User(String fullName, String email, String phone, BigDecimal monthlyIncome, Address address) {
        changeDetails(fullName, email, phone, monthlyIncome, address);
    }

    // PUT replaces every editable field at once.
    public void changeDetails(String fullName, String email, String phone, BigDecimal monthlyIncome, Address address) {
        this.fullName = fullName.trim();
        this.email = normalizeEmail(email);
        this.phone = phone.trim();
        this.monthlyIncome = monthlyIncome;
        this.address = address;
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    // JPA lifecycle callbacks: Hibernate calls these just before the INSERT / UPDATE.
    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public BigDecimal getMonthlyIncome() {
        return monthlyIncome;
    }

    public Address getAddress() {
        return address;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}
