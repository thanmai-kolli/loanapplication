package com.loanapp.notification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * The Kafka consumer. Spring starts a listener container that polls the topic and calls this
 * method once per message. The message arrives as text (JSON) and is turned into
 * LoanStatusChangedEvent here with Jackson.
 *
 * groupId: every instance of notification-service joins the group "notification-service", and Kafka
 * shares the 3 partitions between them, so each message is handled by only one instance.
 * Another service with a different group (say, an audit service) would get every message too.
 *
 * If this method throws, the offset is NOT committed and the error handler in KafkaConsumerConfig
 * retries the message, then moves it to the dead-letter topic.
 */
@Component
public class LoanStatusListener {

    private static final Logger log = LoggerFactory.getLogger(LoanStatusListener.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public LoanStatusListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${loan-events.topic}", groupId = "notification-service")
    public void onLoanStatusChanged(ConsumerRecord<String, String> record) {
        log.debug("Received key {} from partition {} offset {}", record.key(), record.partition(), record.offset());
        notificationService.handle(parse(record.value()));
    }

    private LoanStatusChangedEvent parse(String json) {
        if (json == null) {
            throw new InvalidEventException("The message is empty");
        }
        try {
            return objectMapper.readValue(json, LoanStatusChangedEvent.class);
        } catch (JsonProcessingException e) {
            // Retrying won't fix broken JSON, so this goes straight to the dead-letter topic.
            throw new InvalidEventException("The message is not a valid LoanStatusChangedEvent: " + e.getOriginalMessage());
        }
    }
}
