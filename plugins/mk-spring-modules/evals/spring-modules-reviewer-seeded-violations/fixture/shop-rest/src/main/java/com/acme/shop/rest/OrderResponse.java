package com.acme.shop.rest;

import com.acme.shop.domain.Order;
import java.util.List;
import java.util.UUID;

public record OrderResponse(UUID id, UUID customerId, List<String> productIds) {

    static OrderResponse of(Order order) {
        return new OrderResponse(order.id(), order.customerId(), order.productIds());
    }
}
