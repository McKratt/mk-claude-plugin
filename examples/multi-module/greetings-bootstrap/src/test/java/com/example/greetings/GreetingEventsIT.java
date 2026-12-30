package com.example.greetings;

import com.example.greetings.application.GreetingApplicationService;
import com.example.greetings.domain.CreateGreetingCommand;
import com.example.greetings.message.consumer.GreetingsMessage;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@IntegrationTest
class GreetingEventsIT {

    private static final URI CREATED = URI.create("https://example.com/greetings/events/greeting-created");

    @Autowired
    GreetingApplicationService service;
    @Autowired
    TransactionTemplate transaction;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    KafkaTemplate<Object, Object> kafka;
    @Autowired
    EmbeddedKafkaBroker broker;

    @BeforeEach
    void cleanTables() {
        jdbc.sql("TRUNCATE T_GREETINGS, T_OUTBOX, T_PROCESSED_EVENTS, T_GREETING_COUNTERS").update();
    }

    @Test
    void should_count_the_greeting_when_it_is_created() {
        service.createGreeting(new CreateGreetingCommand("birthday", "Ada"));

        await().untilAsserted(() -> assertThat(count("BIRTHDAY")).isEqualTo(1));
    }

    @Test
    void should_publish_nothing_when_the_use_case_rolls_back() {
        transaction.executeWithoutResult(status -> {
            service.createGreeting(new CreateGreetingCommand("birthday", "Ada"));
            status.setRollbackOnly();
        });

        assertThat(jdbc.sql("SELECT count(*) FROM T_OUTBOX").query(Long.class).single()).isZero();
    }

    @Test
    void should_count_once_when_the_same_event_is_delivered_twice() {
        var event = event(UUID.randomUUID());

        kafka.send("greetings", "key", event);
        kafka.send("greetings", "key", event);
        kafka.send("greetings", "key", event(UUID.randomUUID())); // proves the duplicate was consumed

        await().untilAsserted(() -> assertThat(count("BIRTHDAY")).isEqualTo(2));
    }

    @Test
    void should_park_the_record_in_the_dead_letter_topic_when_it_is_unreadable() {
        var props = KafkaTestUtils.consumerProps(broker, "dlt-" + UUID.randomUUID(), true);
        try (var consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
                new ByteArrayDeserializer()).createConsumer()) {
            consumer.subscribe(List.of("greetings.DLT"));

            kafka.send("greetings", "key", "not json".getBytes(StandardCharsets.UTF_8));

            var parked = KafkaTestUtils.getSingleRecord(consumer, "greetings.DLT", Duration.ofSeconds(20));
            assertThat(parked.value()).asString(StandardCharsets.UTF_8).isEqualTo("not json");
        }
    }

    private static GreetingsMessage event(UUID eventId) {
        return new GreetingsMessage(CREATED, "{\"eventId\": \"%s\", \"greetingType\": \"BIRTHDAY\"}".formatted(eventId));
    }

    private long count(String type) {
        return jdbc.sql("SELECT coalesce(sum(N_COUNT), 0) FROM T_GREETING_COUNTERS WHERE S_TYPE = ?")
                .param(type).query(Long.class).single();
    }
}
