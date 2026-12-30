package com.example.greetings.message.consumer;

/** A message that will never be readable: it goes to the dead-letter topic without being retried. */
public class UnreadableMessageException extends RuntimeException {

    public UnreadableMessageException(String message, Throwable cause) {
        super(message, cause);
    }
}
