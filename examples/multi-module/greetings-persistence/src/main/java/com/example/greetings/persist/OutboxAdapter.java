package com.example.greetings.persist;

import com.example.greetings.domain.event.EventEmitter;
import com.example.greetings.domain.event.EventOutbox;
import com.example.greetings.domain.event.GreetingCreated;
import com.example.greetings.domain.event.GreetingsEvent;
import com.example.greetings.domain.event.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Transactional outbox: the event is a row written by the transaction of the use case, sent later by the producer. */
// shortcut: sent rows and processed event ids are never purged; add a scheduled delete before the tables grow large
@Component
@RequiredArgsConstructor
public class OutboxAdapter implements EventEmitter, EventOutbox {

    private final JdbcClient jdbc;
    private final JsonMapper jsonMapper;

    @Override
    public void emit(GreetingsEvent event) {
        // Exhaustive on the sealed interface: a new event does not compile until it has a type.
        var type = switch (event) {
            case GreetingCreated _ -> "https://example.com/greetings/events/greeting-created";
        };
        jdbc.sql("INSERT INTO T_OUTBOX (S_EVENT_ID, S_AGGREGATE_ID, S_TYPE, S_PAYLOAD) VALUES (?, ?, ?, ?)")
                .params(event.eventId(), event.aggregateId(), type, jsonMapper.writeValueAsString(event))
                .update();
    }

    @Override
    public List<OutboxMessage> pending(int max) {
        return jdbc.sql("""
                        SELECT S_EVENT_ID, S_AGGREGATE_ID, S_TYPE, S_PAYLOAD FROM T_OUTBOX
                        WHERE TS_SENTAT IS NULL ORDER BY PK_T_OUTBOX LIMIT ?""")
                .param(max)
                .query((rs, row) -> new OutboxMessage(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                        URI.create(rs.getString(3)), rs.getString(4)))
                .list();
    }

    @Override
    public void markSent(UUID eventId) {
        jdbc.sql("UPDATE T_OUTBOX SET TS_SENTAT = now() WHERE S_EVENT_ID = ?").param(eventId).update();
    }
}
