package com.loanapp.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes loan events with KafkaTemplate.
 *
 * Key = userId: Kafka sends every message with the same key to the same partition, and keeps
 * the order inside a partition. So one user's events are always read in the order they happened.
 *
 * send() is asynchronous: it returns at once and the result arrives later in whenComplete.
 * If Kafka is down, the loan application is already saved; the failure is only logged.
 * (The transactional outbox pattern would guarantee delivery; it's left out to keep this simple.)
 */
@Component
public class KafkaLoanEventPublisher implements LoanEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaLoanEventPublisher.class);

    private final KafkaTemplate<String, LoanStatusChangedEvent> kafkaTemplate;
    private final String topic;

    public KafkaLoanEventPublisher(KafkaTemplate<String, LoanStatusChangedEvent> kafkaTemplate,
                                   @Value("${loan-events.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publish(LoanStatusChangedEvent event) {
        String key = String.valueOf(event.userId());
        try {
            kafkaTemplate.send(topic, key, event).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Could not publish event {} for loan application {}: {}",
                            event.eventId(), event.loanApplicationId(), error.getMessage());
                } else {
                    log.info("Published {} event {} for loan application {} to {} partition {} offset {}",
                            event.status(), event.eventId(), event.loanApplicationId(), topic,
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (RuntimeException e) {
            // Some failures are thrown straight from send() instead of completing the future.
            log.error("Could not publish event {} for loan application {}: {}",
                    event.eventId(), event.loanApplicationId(), e.getMessage());
        }
    }
}
