package com.loanapp.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Turns a loan status event into a notification.
 *
 * Idempotent: the same event handled twice gives one notification. Kafka guarantees at-least-once
 * delivery to us (a message can come again, for example after a crash before the offset was
 * committed), so this check is what makes the end result "exactly once".
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final Set<String> KNOWN_STATUSES = Set.of("APPROVED", "REJECTED");

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public void handle(LoanStatusChangedEvent event) {
        validate(event);

        if (repository.existsByEventId(event.eventId())) {
            log.info("Event {} was already handled; ignoring the duplicate", event.eventId());
            return;
        }

        String message = messageFor(event);
        try {
            repository.saveAndFlush(new Notification(event.eventId(), event.loanApplicationId(), event.userId(),
                    event.status(), message));
        } catch (DataIntegrityViolationException e) {
            // The unique key on event_id: another delivery of this event was saved a moment ago.
            log.info("Event {} was already handled; ignoring the duplicate", event.eventId());
            return;
        }

        // Stands in for sending an SMS, email or push notification.
        log.info("NOTIFY user {}: {}", event.userId(), message);
    }

    @Transactional(readOnly = true)
    public Page<Notification> list(Long userId, Pageable pageable) {
        return userId == null ? repository.findAll(pageable) : repository.findByUserId(userId, pageable);
    }

    private static void validate(LoanStatusChangedEvent event) {
        if (event == null || event.eventId() == null || event.eventId().isBlank()) {
            throw new InvalidEventException("The event has no eventId");
        }
        if (event.loanApplicationId() == null || event.userId() == null) {
            throw new InvalidEventException("Event " + event.eventId() + " has no loanApplicationId or userId");
        }
        if (!KNOWN_STATUSES.contains(event.status())) {
            throw new InvalidEventException("Event " + event.eventId() + " has an unknown status: " + event.status());
        }
    }

    static String messageFor(LoanStatusChangedEvent event) {
        String start = "Hi " + (event.applicantName() == null ? "there" : event.applicantName())
                + ", your " + event.purpose() + " loan application #" + event.loanApplicationId()
                + " for Rs. " + event.amount().toPlainString() + " over " + event.tenureMonths() + " months";
        if ("APPROVED".equals(event.status())) {
            return start + " is APPROVED. Your monthly EMI is Rs. " + event.monthlyEmi().toPlainString() + ".";
        }
        return start + " is REJECTED. Reason: " + event.reason() + ".";
    }
}
