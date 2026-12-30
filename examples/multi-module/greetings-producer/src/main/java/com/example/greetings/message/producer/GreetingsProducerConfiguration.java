package com.example.greetings.message.producer;

import com.example.greetings.domain.event.EventOutbox;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GreetingsProducerProperties.class)
public class GreetingsProducerConfiguration {

    @Bean
    OutboxRelay outboxRelay(EventOutbox outbox, KafkaTemplate<Object, Object> template,
                            GreetingsProducerProperties properties) {
        return new OutboxRelay(outbox, template, properties);
    }
}
