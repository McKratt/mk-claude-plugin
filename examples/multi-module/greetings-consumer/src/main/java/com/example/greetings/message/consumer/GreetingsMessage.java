package com.example.greetings.message.consumer;

import java.net.URI;
import java.util.Objects;

public record GreetingsMessage(URI type, String payload) {
    public GreetingsMessage {
        Objects.requireNonNull(type);
        Objects.requireNonNull(payload);
    }
}
