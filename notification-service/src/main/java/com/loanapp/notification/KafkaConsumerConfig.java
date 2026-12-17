package com.loanapp.notification;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * What happens when a message can't be handled.
 *
 *   1. Retry: up to 3 more times, 1 second apart (for short problems, such as MySQL restarting).
 *   2. Then give up on that message: publish it to "loan-status-changed.DLT" (the dead-letter topic)
 *      and commit its offset, so the consumer moves on instead of being stuck forever.
 *   Messages that can never succeed (InvalidEventException: broken JSON, no eventId ...) skip the retries.
 *
 * Spring Boot gives this DefaultErrorHandler bean to every @KafkaListener automatically.
 * Someone can look at the DLT later (Kafka UI), fix the cause, and send the messages again.
 */
@Configuration
public class KafkaConsumerConfig {

    @Bean
    public NewTopic loanStatusChangedTopic(@Value("${loan-events.topic}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }

    // Same number of partitions: a failed message goes to the same partition number in the DLT.
    @Bean
    public NewTopic loanStatusChangedDeadLetterTopic(@Value("${loan-events.topic}") String topic) {
        return TopicBuilder.name(topic + ".DLT").partitions(3).replicas(1).build();
    }

    // kafkaTemplate is Spring Boot's own, set up from spring.kafka.producer in application.yml (text in, text out).
    // The destination is written out on purpose: same topic name + ".DLT", same partition number.
    // (Without it, Spring Kafka picks its own default name, which differs between versions.)
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafkaTemplate) {
        DeadLetterPublishingRecoverer toDeadLetterTopic = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, exception) -> new TopicPartition(record.topic() + ".DLT", record.partition()));
        DefaultErrorHandler handler = new DefaultErrorHandler(toDeadLetterTopic, new FixedBackOff(1000L, 3L));
        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }
}
