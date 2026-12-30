package com.example.greetings.rest;

import com.example.greetings.domain.Greeting;
import org.springframework.stereotype.Component;

@Component
public class GreetingMapper {
    public GreetingMessage mapToMessage(Greeting greeting) {
        return new GreetingMessage(greeting.getMessage());
    }

    public GreetingJson mapToJson(Greeting greeting) {
        return new GreetingJson(greeting.getType().name(), greeting.getName());
    }

    public IdentifiedGreetingMessage mapToIdentifiedMessage(Greeting greeting) {
        return new IdentifiedGreetingMessage(greeting.getIdentifier().toString(), greeting.getMessage());
    }
}
