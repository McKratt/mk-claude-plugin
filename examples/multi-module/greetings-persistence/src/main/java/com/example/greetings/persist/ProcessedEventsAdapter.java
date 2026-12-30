package com.example.greetings.persist;

import com.example.greetings.domain.event.ProcessedEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProcessedEventsAdapter implements ProcessedEvents {

    private final JdbcClient jdbc;

    @Override
    public boolean register(UUID eventId) {
        // Not JpaRepository.save(): with an assigned id it merges, and a duplicate would pass silently.
        return jdbc.sql("INSERT INTO T_PROCESSED_EVENTS (S_EVENT_ID) VALUES (?) ON CONFLICT DO NOTHING")
                .param(eventId)
                .update() == 1;
    }
}
