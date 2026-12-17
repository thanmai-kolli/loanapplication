package com.loanapp.events;

import com.jayway.jsonpath.JsonPath;
import com.loanapp.userclient.UserLookup;
import com.loanapp.userclient.UserSummary;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The real KafkaTemplate against a real (embedded) Kafka broker that runs inside the test.
 * spring.embedded.kafka.brokers is the broker's address, set by @EmbeddedKafka.
 * user-service is still faked; MySQL is real (loan_db_test).
 */
@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 3, topics = KafkaLoanEventPublisherTest.TOPIC)
class KafkaLoanEventPublisherTest {

    static final String TOPIC = "loan-status-changed";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmbeddedKafkaBroker broker;

    @MockitoBean
    private UserLookup userLookup;

    @Test
    void applyingForALoanPutsAnEventOnTheTopicKeyedByUserId() throws Exception {
        when(userLookup.findUser(7L))
                .thenReturn(Optional.of(new UserSummary(7L, "Asha Rao", new BigDecimal("50000"))));

        mockMvc.perform(post("/api/loan-applications").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId": 7, "amount": 1000000, "tenureMonths": 60, "purpose": "CAR"}
                                """))
                .andExpect(status().isCreated());

        try (Consumer<String, String> consumer = testConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            ConsumerRecord<String, String> record = KafkaTestUtils.getSingleRecord(consumer, TOPIC, Duration.ofSeconds(15));

            assertThat(record.key()).isEqualTo("7");
            String json = record.value();
            assertThat((String) JsonPath.read(json, "$.eventId")).isNotBlank();
            assertThat((String) JsonPath.read(json, "$.status")).isEqualTo("APPROVED");
            assertThat((String) JsonPath.read(json, "$.applicantName")).isEqualTo("Asha Rao");
            assertThat((String) JsonPath.read(json, "$.purpose")).isEqualTo("CAR");
            assertThat(((Number) JsonPath.read(json, "$.monthlyEmi")).doubleValue()).isEqualTo(21493.90);
            // No Java class name in the headers: consumers decide their own type.
            assertThat(record.headers().lastHeader("__TypeId__")).isNull();
        }
    }

    // Reads the JSON as plain text, the way any consumer in any language would see it.
    private Consumer<String, String> testConsumer() {
        return new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString(),
                ConsumerConfig.GROUP_ID_CONFIG, "publisher-test",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class));
    }
}
