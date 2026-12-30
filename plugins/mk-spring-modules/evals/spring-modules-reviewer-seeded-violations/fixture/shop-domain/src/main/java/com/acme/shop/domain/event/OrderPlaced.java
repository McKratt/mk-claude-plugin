package com.acme.shop.domain.event;

import com.acme.shop.domain.Order;
import java.util.UUID;

public record OrderPlaced(UUID orderId, UUID customerId) {

    public static OrderPlaced of(Order order) {
        return new OrderPlaced(order.id(), order.customerId());
    }
}
