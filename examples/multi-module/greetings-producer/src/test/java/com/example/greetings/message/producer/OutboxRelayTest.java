package com.example.greetings.message.producer;

import com.example.greetings.domain.event.EventOutbox;
import com.example.greetings.domain.event.OutboxMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {

    @Mock
    EventOutbox outbox;
    @Mock
    KafkaTemplate<Object, Object> template;

    @Test
    void should_keep_the_events_and_stop_when_the_broker_refuses_one() {
        var first = new OutboxMessage(UUID.randomUUID(), UUID.randomUUID(), URI.create("urn:test"), "{}");
        var second = new OutboxMessage(UUID.randomUUID(), UUID.randomUUID(), URI.create("urn:test"), "{}");
        given(outbox.pending(100)).willReturn(List.of(first, second));
        given(template.send(any(), any(), any()))
                .willReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));
        var relay = new OutboxRelay(outbox, template,
                new GreetingsProducerProperties("greetings", Duration.ofSeconds(1)));

        relay.relay();

        then(template).should(times(1)).send(any(), any(), any());
        then(outbox).should(times(0)).markSent(any());
    }
}
