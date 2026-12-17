package com.loanapp.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Creates the topic at startup if it doesn't exist (Spring's KafkaAdmin does this for every NewTopic bean).
 * 3 partitions: up to 3 consumers in one group can read in parallel.
 * 1 replica: there is only one broker locally; production would use 3.
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic loanStatusChangedTopic(@Value("${loan-events.topic}") String topic) {
        return TopicBuilder.name(topic).partitions(3).replicas(1).build();
    }
}
