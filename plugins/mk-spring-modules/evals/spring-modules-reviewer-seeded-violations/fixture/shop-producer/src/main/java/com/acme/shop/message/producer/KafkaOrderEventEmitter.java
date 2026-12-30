package com.acme.shop.message.producer;

import com.acme.shop.domain.event.EventEmitter;
import com.acme.shop.domain.event.OrderPlaced;
import org.springframework.kafka.core.KafkaTemplate;

public class KafkaOrderEventEmitter implements EventEmitter {

    private static final String TOPIC = "shop.orders.v1";

    private final KafkaTemplate<String, String> kafka;

    public KafkaOrderEventEmitter(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void emit(OrderPlaced event) {
        kafka.send(TOPIC, event.orderId().toString(), event.toString());
    }
}
