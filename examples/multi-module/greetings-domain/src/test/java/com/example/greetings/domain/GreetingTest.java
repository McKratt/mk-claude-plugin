package com.example.greetings.domain;

import com.example.greetings.domain.exception.GreetingUnmodifiableTypeException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GreetingTest {

    @Test
    void should_change_the_message_when_the_type_changes() {
        var greeting = Greeting.of("birthday").to("Ada").build();

        greeting.updateTypeFor("anniversary");

        assertThat(greeting.getMessage()).isEqualTo("Joyful Anniversary Ada !");
    }

    @Test
    void should_refuse_the_change_when_the_greeting_is_for_christmas() {
        var greeting = Greeting.of("christmas").to("Ada").build();

        assertThatThrownBy(() -> greeting.updateTypeFor("birthday"))
                .isInstanceOf(GreetingUnmodifiableTypeException.class);
    }
}
