package com.loanapp.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // Was this event already handled? (the first idempotency check; the unique key is the second)
    boolean existsByEventId(String eventId);

    // WHERE user_id = ?  (uses the idx_notifications_user_id index)
    Page<Notification> findByUserId(Long userId, Pageable pageable);
}
