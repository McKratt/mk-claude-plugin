package com.example.greetings.domain.event;

/** Called inside the transaction of the use case: the event must be stored with it, not sent. */
public interface EventEmitter {

    void emit(GreetingsEvent event);
}
