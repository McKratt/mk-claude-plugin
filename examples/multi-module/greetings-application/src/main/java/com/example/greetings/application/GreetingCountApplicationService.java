package com.example.greetings.application;

import com.example.greetings.domain.GreetingCounter;
import com.example.greetings.domain.GreetingType;
import com.example.greetings.domain.event.ProcessedEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GreetingCountApplicationService {
    private final ProcessedEvents processedEvents;
    private final GreetingCounter counter;

    /** Events are delivered at least once: registering and counting commit together, so a redelivery changes nothing. */
    @Transactional
    public void recordCreation(UUID eventId, String greetingType) {
        if (processedEvents.register(eventId)) {
            counter.increment(GreetingType.of(greetingType));
        }
    }
}
