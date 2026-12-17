package com.loanapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starts notification-service on port 8084. It listens to the Kafka topic loan-status-changed,
 * "notifies" the user (a log line, standing in for SMS or email) and keeps a record in notification_db.
 * It never calls the other services: everything it needs is inside the event.
 */
@SpringBootApplication
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
