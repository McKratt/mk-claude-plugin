package com.example.greetings.domain.event;

import java.util.List;
import java.util.UUID;

/** The stored events that still have to reach the broker. */
public interface EventOutbox {

    List<OutboxMessage> pending(int max);

    void markSent(UUID eventId);
}
