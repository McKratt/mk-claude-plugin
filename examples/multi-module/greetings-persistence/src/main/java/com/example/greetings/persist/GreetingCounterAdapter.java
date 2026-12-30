package com.example.greetings.persist;

import com.example.greetings.domain.GreetingCounter;
import com.example.greetings.domain.GreetingType;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GreetingCounterAdapter implements GreetingCounter {

    private final JdbcClient jdbc;

    @Override
    public void increment(GreetingType type) {
        jdbc.sql("""
                        INSERT INTO T_GREETING_COUNTERS (S_TYPE, N_COUNT) VALUES (?, 1)
                        ON CONFLICT (S_TYPE) DO UPDATE SET N_COUNT = T_GREETING_COUNTERS.N_COUNT + 1""")
                .param(type.name())
                .update();
    }
}
