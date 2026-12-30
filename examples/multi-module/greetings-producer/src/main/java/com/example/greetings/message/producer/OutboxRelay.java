package com.example.greetings.message.producer;

import com.example.greetings.domain.event.EventOutbox;
import com.example.greetings.domain.event.OutboxMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import static java.util.concurrent.TimeUnit.MILLISECONDS;

/**
 * Sends the pending events, oldest first. An event is marked sent only once the broker acknowledged it, so it is
 * delivered at least once: consumers must be idempotent.
 */
@Slf4j
@RequiredArgsConstructor
public class OutboxRelay {

    private final EventOutbox outbox;
    private final KafkaTemplate<Object, Object> template;
    private final GreetingsProducerProperties properties;

    // shortcut: one instance only, several would send duplicates; lock the rows (FOR UPDATE SKIP LOCKED) to scale out
    @Scheduled(fixedDelayString = "${greetings.message.producer.relay-delay:1s}")
    public void relay() {
        for (OutboxMessage message : outbox.pending(100)) {
            try {
                template.send(properties.topicName(), message.aggregateId().toString(),
                                new GreetingsMessage(message.type(), message.payload()))
                        .get(properties.sendTimeout().toMillis(), MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | RuntimeException e) {
                // Stop here: sending the next ones first would break the order.
                log.warn("Event {} not sent, retrying later", message.eventId(), e);
                return;
            }
            outbox.markSent(message.eventId());
        }
    }
}
