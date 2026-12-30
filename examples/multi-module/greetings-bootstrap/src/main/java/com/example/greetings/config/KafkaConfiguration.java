package com.example.greetings.config;

import com.example.greetings.message.producer.GreetingsProducerProperties;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.springframework.boot.kafka.autoconfigure.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class KafkaConfiguration {

    @Bean
    NewTopic greetingsTopic(GreetingsProducerProperties properties) {
        return new NewTopic(properties.topicName(), 1, (short) 1);
    }

    @Bean
    NewTopic greetingsDeadLetterTopic(GreetingsProducerProperties properties) {
        return new NewTopic(properties.topicName() + ".DLT", 1, (short) 1);
    }

    /**
     * One producer for both directions: the relay sends envelopes, the dead-letter recoverer sends either the
     * consumer's envelope or, when it could not be deserialized, the raw bytes.
     */
    @Bean
    @SuppressWarnings("unchecked")
    DefaultKafkaProducerFactoryCustomizer producerFactoryCustomizer() {
        return factory -> {
            var json = new JacksonJsonSerializer<>().noTypeInfo();
            Map<Class<?>, Serializer<?>> serializers = Map.of(
                    byte[].class, new ByteArraySerializer(),
                    com.example.greetings.message.producer.GreetingsMessage.class, json,
                    com.example.greetings.message.consumer.GreetingsMessage.class, json);
            ((DefaultKafkaProducerFactory<Object, Object>) factory)
                    .setValueSerializer(new DelegatingByTypeSerializer(serializers));
        };
    }
}
