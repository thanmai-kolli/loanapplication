package com.loanapp.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * One notification sent to a user. Stored in the table "notifications".
 *
 * event_id is UNIQUE: Kafka may deliver the same message more than once (at-least-once), and the
 * database refuses a second row for the same event. That makes the consumer idempotent.
 */
@Entity
@Table(name = "notifications",
        uniqueConstraints = @UniqueConstraint(name = "uk_notifications_event_id", columnNames = "event_id"),
        indexes = @Index(name = "idx_notifications_user_id", columnList = "user_id"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    @Column(name = "loan_application_id", nullable = false)
    private Long loanApplicationId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "loan_status", nullable = false, length = 20)
    private String loanStatus;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // For JPA only.
    protected Notification() {
    }

    public Notification(String eventId, Long loanApplicationId, Long userId, String loanStatus, String message) {
        this.eventId = eventId;
        this.loanApplicationId = loanApplicationId;
        this.userId = userId;
        this.loanStatus = loanStatus;
        this.message = message;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public Long getLoanApplicationId() {
        return loanApplicationId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getLoanStatus() {
        return loanStatus;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
