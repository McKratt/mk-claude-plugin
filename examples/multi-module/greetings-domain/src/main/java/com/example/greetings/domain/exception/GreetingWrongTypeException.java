package com.example.greetings.domain.exception;

public class GreetingWrongTypeException extends RuntimeException {

    public GreetingWrongTypeException(String type, Throwable cause) {
        super("Unknown greeting type %s".formatted(type), cause);
    }
}
