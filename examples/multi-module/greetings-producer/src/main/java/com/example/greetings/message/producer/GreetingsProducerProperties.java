package com.example.greetings.message.producer;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "greetings.message.producer")
public record GreetingsProducerProperties(String topicName, Duration sendTimeout) {
}
