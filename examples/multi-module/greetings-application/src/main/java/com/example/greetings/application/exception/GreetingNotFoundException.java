package com.example.greetings.application.exception;

import java.util.UUID;

public class GreetingNotFoundException extends RuntimeException {

    public GreetingNotFoundException(UUID identifier) {
        super("Greeting with identifier %s not found".formatted(identifier));
    }
}
