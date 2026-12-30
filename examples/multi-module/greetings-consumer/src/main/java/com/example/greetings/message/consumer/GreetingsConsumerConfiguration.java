package com.example.greetings.message.consumer;

import com.example.greetings.application.GreetingCountApplicationService;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
@PropertySource("classpath:config/consumer.properties")
public class GreetingsConsumerConfiguration {

    @Bean
    GreetingsMessageProcessor greetingsMessageProcessor(GreetingCountApplicationService service, JsonMapper mapper) {
        return new GreetingsMessageProcessor(service, mapper);
    }

    /** Retries twice, then parks the record in the dead-letter topic and goes on. */
    @Bean
    CommonErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, exception) -> new TopicPartition(record.topic() + ".DLT", -1));
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1_000, 2));
        handler.addNotRetryableExceptions(UnreadableMessageException.class);
        return handler;
    }
}
