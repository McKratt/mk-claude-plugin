package com.example.greetings.message.consumer;

import java.util.Objects;
import java.util.UUID;

/** What this consumer reads from the event; the other fields are ignored. */
record GreetingCreatedPayload(UUID eventId, String greetingType) {
    GreetingCreatedPayload {
        Objects.requireNonNull(eventId);
        Objects.requireNonNull(greetingType);
    }
}
