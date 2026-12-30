package com.example.greetings.persist;

import com.example.greetings.domain.Greeting;
import com.example.greetings.domain.GreetingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class GreetingRepositoryJPAAdapter implements GreetingRepository {

    private final GreetingJpaRepository repository;
    private final GreetingTypeJpaRepository typesRepository;

    @Override
    public Greeting put(Greeting greeting) {
        var type = typesRepository.findByName(greeting.getType().name())
                .orElseThrow(() -> new IllegalStateException("Type %s is not in T_TYPES".formatted(greeting.getType())));
        var entity = repository.findByIdentifier(greeting.getIdentifier().toString())
                .orElseGet(() -> {
                    var created = new GreetingJpaEntity();
                    created.setIdentifier(greeting.getIdentifier().toString());
                    created.setName(greeting.getName());
                    return created;
                });
        entity.setType(type);
        repository.save(entity);
        return greeting;
    }

    @Override
    public Optional<Greeting> find(UUID identifier) {
        return repository.findByIdentifier(identifier.toString()).map(entity ->
                Greeting.of(entity.getType().getName())
                        .to(entity.getName())
                        .withIdentifier(identifier)
                        .build());
    }
}
