package com.example.greetings.domain.exception;

public class GreetingUnmodifiableTypeException extends RuntimeException {

    public GreetingUnmodifiableTypeException(String from, String to) {
        super("A %s greeting cannot become a %s one".formatted(from, to));
    }
}
