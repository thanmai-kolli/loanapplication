package com.loanapp.notification;

import java.time.LocalDateTime;

// What the API sends back for one notification.
public record NotificationResponse(
        Long id,
        String eventId,
        Long loanApplicationId,
        Long userId,
        String loanStatus,
        String message,
        LocalDateTime createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getEventId(),
                notification.getLoanApplicationId(),
                notification.getUserId(),
                notification.getLoanStatus(),
                notification.getMessage(),
                notification.getCreatedAt());
    }
}
