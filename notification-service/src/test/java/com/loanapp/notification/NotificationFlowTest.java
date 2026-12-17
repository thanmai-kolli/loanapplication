package com.loanapp.notification;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole consumer side against a real (embedded) Kafka broker and MySQL (notification_db_test):
 * the test sends JSON to the topic exactly as loan-application-service would, then checks what
 * the listener did. The listener runs on its own thread, so the test waits with await().
 */
@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 3, topics = {NotificationFlowTest.TOPIC, NotificationFlowTest.DLT})
class NotificationFlowTest {

    static final String TOPIC = "loan-status-changed";
    static final String DLT = "loan-status-changed.DLT";

    @Autowired
    private EmbeddedKafkaBroker broker;

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private MockMvc mockMvc;

    private KafkaTemplate<String, String> sender;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        sender = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                Map.<String, Object>of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString()),
                new StringSerializer(), new StringSerializer()));
    }

    @Test
    void anApprovedLoanEventBecomesANotification() throws Exception {
        send("5", event(UUID.randomUUID().toString(), 5, "APPROVED"));

        await().atMost(Duration.ofSeconds(20)).until(() -> repository.count() == 1);

        mockMvc.perform(get("/api/notifications").param("userId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].loanStatus").value("APPROVED"))
                .andExpect(jsonPath("$.content[0].message").value(containsString("Asha Rao")))
                .andExpect(jsonPath("$.content[0].message").value(containsString("EMI is Rs. 21493.90")));
    }

    @Test
    void theSameEventDeliveredTwiceGivesOneNotification() throws Exception {
        String repeated = UUID.randomUUID().toString();
        String other = UUID.randomUUID().toString();

        // Same key, so same partition: Kafka keeps them in this order.
        send("6", event(repeated, 6, "APPROVED"));
        send("6", event(repeated, 6, "APPROVED"));
        send("6", event(other, 6, "REJECTED"));

        // When the last one is saved, the duplicate before it has been handled too.
        await().atMost(Duration.ofSeconds(20)).until(() -> repository.existsByEventId(other));
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void messagesThatCanNeverBeHandledGoToTheDeadLetterTopic() throws Exception {
        String noEventId = event("", 9, "APPROVED");
        send("9", "this is not json");
        send("9", noEventId);

        List<String> deadLetters = new ArrayList<>();
        try (Consumer<String, String> consumer = dltConsumer()) {
            consumer.subscribe(List.of(DLT));
            long end = System.currentTimeMillis() + 30_000;
            while (deadLetters.size() < 2 && System.currentTimeMillis() < end) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    deadLetters.add(record.value());
                }
            }
        }

        assertThat(deadLetters).hasSize(2);
        assertThat(deadLetters).contains("this is not json");
        assertThat(repository.count()).isZero();
    }

    private void send(String key, String json) throws Exception {
        sender.send(TOPIC, key, json).get(10, TimeUnit.SECONDS);
    }

    // The JSON that loan-application-service publishes.
    private static String event(String eventId, long userId, String status) {
        return """
                {"eventId": "%s", "loanApplicationId": 12, "userId": %d, "applicantName": "Asha Rao",
                 "status": "%s", "amount": 1000000, "tenureMonths": 60, "purpose": "CAR",
                 "monthlyEmi": 21493.90, "reason": "EMI of 21493.90 is 43.0%% of the monthly income",
                 "occurredAt": "2026-12-17T10:15:30Z"}
                """.formatted(eventId, userId, status);
    }

    private Consumer<String, String> dltConsumer() {
        return new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString(),
                ConsumerConfig.GROUP_ID_CONFIG, "dlt-test",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class));
    }
}
