package com.example.greetings.domain.event;

import java.util.UUID;

public sealed interface GreetingsEvent permits GreetingCreated {

    UUID eventId();

    UUID aggregateId();
}
