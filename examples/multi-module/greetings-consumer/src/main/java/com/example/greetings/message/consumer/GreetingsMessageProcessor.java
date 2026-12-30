package com.example.greetings.message.consumer;

import com.example.greetings.application.GreetingCountApplicationService;
import com.example.greetings.domain.exception.GreetingWrongTypeException;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;

/** Returns only once the use case has committed: the offset is committed after that. */
@RequiredArgsConstructor
public class GreetingsMessageProcessor {

    private static final URI GREETING_CREATED = URI.create("https://example.com/greetings/events/greeting-created");

    private final GreetingCountApplicationService service;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "${greetings.message.topic}")
    public void process(GreetingsMessage message) {
        if (!GREETING_CREATED.equals(message.type())) {
            return; // another event of the topic, not for this consumer
        }
        try {
            var payload = jsonMapper.readValue(message.payload(), GreetingCreatedPayload.class);
            service.recordCreation(payload.eventId(), payload.greetingType());
        } catch (JacksonException | GreetingWrongTypeException e) {
            throw new UnreadableMessageException("Unreadable greeting-created payload", e);
        }
    }
}
