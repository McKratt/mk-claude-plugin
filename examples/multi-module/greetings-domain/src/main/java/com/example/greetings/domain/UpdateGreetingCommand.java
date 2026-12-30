package com.example.greetings.domain;

import java.util.Objects;
import java.util.UUID;

public record UpdateGreetingCommand(UUID identifier, String newType) {
    public UpdateGreetingCommand {
        Objects.requireNonNull(identifier, "Identifier should not be null");
        Objects.requireNonNull(newType, "New type should not be null");
    }
}
