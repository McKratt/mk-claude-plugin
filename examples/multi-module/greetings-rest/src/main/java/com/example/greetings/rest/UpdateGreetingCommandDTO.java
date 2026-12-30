package com.example.greetings.rest;

import java.util.Objects;

/** Validates itself, so that a missing field fails the deserialization and answers 400. */
public record UpdateGreetingCommandDTO(String newType) {
    public UpdateGreetingCommandDTO {
        Objects.requireNonNull(newType, "newType should not be null");
    }
}
