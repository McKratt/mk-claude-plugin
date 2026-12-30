package com.acme.shop.message.producer;

import com.acme.shop.domain.event.EventEmitter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
public class OrderProducerConfiguration {

    @Bean
    EventEmitter orderEventEmitter(KafkaTemplate<String, String> kafka) {
        return new KafkaOrderEventEmitter(kafka);
    }
}
