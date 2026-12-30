package com.example.greetings.domain.event;

import java.util.UUID;

public interface ProcessedEvents {

    /** Registers the event in the current transaction; false when it was already there. */
    boolean register(UUID eventId);
}
