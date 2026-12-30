package com.example.greetings.message.producer;

import java.net.URI;

/** The envelope on the wire. The consumer keeps its own copy: adapters share no class. */
public record GreetingsMessage(URI type, String payload) {
}
