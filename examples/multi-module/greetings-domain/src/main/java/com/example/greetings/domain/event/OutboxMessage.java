package com.example.greetings.domain.event;

import java.net.URI;
import java.util.UUID;

public record OutboxMessage(UUID eventId, UUID aggregateId, URI type, String payload) {
}
