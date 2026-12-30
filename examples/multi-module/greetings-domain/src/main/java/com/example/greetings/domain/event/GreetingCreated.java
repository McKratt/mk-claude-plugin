package com.example.greetings.domain.event;

import com.example.greetings.domain.Greeting;

import java.time.Instant;
import java.util.UUID;

public record GreetingCreated(UUID eventId, UUID aggregateId, String greetingType, Instant raisedAt)
        implements GreetingsEvent {

    public static GreetingCreated of(Greeting greeting) {
        return new GreetingCreated(UUID.randomUUID(), greeting.getIdentifier(), greeting.getType().name(), Instant.now());
    }
}
