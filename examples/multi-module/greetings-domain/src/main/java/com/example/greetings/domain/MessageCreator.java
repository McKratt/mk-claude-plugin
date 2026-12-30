package com.example.greetings.domain;

@FunctionalInterface
public interface MessageCreator {

    String createMessage(String name);
}
