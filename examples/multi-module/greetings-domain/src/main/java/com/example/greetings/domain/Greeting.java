package com.example.greetings.domain;

import com.example.greetings.domain.exception.GreetingMissingNameException;
import com.example.greetings.domain.exception.GreetingUnmodifiableTypeException;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

@Getter
public class Greeting {

    private final UUID identifier;
    private final String name;
    private GreetingType type;

    private Greeting(UUID identifier, String name, GreetingType type) {
        this.identifier = identifier;
        this.name = name;
        this.type = type;
    }

    public static TypedBuilder of(String type) {
        return new Builder(type);
    }

    public String getMessage() {
        return type.createMessage(name);
    }

    public void updateTypeFor(String type) {
        var newType = GreetingType.of(type);
        if (!this.type.canBeChangedFor(newType)) {
            throw new GreetingUnmodifiableTypeException(this.type.name(), newType.name());
        }
        this.type = newType;
    }

    public interface TypedBuilder {

        Builder to(String name);
    }

    public static class Builder implements TypedBuilder {

        private final GreetingType type;
        private @Nullable String name;
        private @Nullable UUID identifier;

        private Builder(String type) {
            this.type = GreetingType.of(type);
        }

        @Override
        public Builder to(String name) {
            if (name.isBlank()) {
                throw new GreetingMissingNameException();
            }
            this.name = name;
            return this;
        }

        public Builder withIdentifier(UUID identifier) {
            this.identifier = identifier;
            return this;
        }

        public Greeting build() {
            return new Greeting(identifier == null ? UUID.randomUUID() : identifier, Objects.requireNonNull(name), type);
        }
    }
}
