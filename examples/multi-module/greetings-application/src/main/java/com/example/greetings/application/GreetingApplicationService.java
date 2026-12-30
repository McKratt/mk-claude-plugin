package com.example.greetings.application;

import com.example.greetings.application.exception.GreetingNotFoundException;
import com.example.greetings.domain.CreateGreetingCommand;
import com.example.greetings.domain.Greeting;
import com.example.greetings.domain.GreetingRepository;
import com.example.greetings.domain.UpdateGreetingCommand;
import com.example.greetings.domain.event.EventEmitter;
import com.example.greetings.domain.event.GreetingCreated;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GreetingApplicationService {
    private final GreetingRepository repository;
    private final EventEmitter emitter;

    @Transactional
    public Greeting createGreeting(CreateGreetingCommand command) {
        var greeting = repository.put(Greeting.of(command.type()).to(command.name()).build());
        emitter.emit(GreetingCreated.of(greeting));
        return greeting;
    }

    @Transactional
    public Greeting changeType(UpdateGreetingCommand command) {
        Greeting greeting = read(command.identifier());
        greeting.updateTypeFor(command.newType());
        return repository.put(greeting);
    }

    @Transactional(readOnly = true)
    public Greeting read(UUID identifier) {
        return repository.find(identifier)
                .orElseThrow(() -> new GreetingNotFoundException(identifier));
    }
}
