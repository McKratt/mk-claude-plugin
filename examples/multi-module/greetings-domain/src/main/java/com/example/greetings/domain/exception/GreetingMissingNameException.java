package com.example.greetings.domain.exception;

public class GreetingMissingNameException extends RuntimeException {

    public GreetingMissingNameException() {
        super("A greeting needs a name");
    }
}
