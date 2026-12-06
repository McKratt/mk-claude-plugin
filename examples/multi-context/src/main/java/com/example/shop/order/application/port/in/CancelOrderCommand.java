package com.example.shop.order.application.port.in;

import com.example.shop.common.Preconditions;
import com.example.shop.order.domain.OrderId;

/** Input model of exactly one use case. It validates itself on construction. */
public record CancelOrderCommand(OrderId orderId) {

    public CancelOrderCommand {
        Preconditions.requireNonNull(orderId, "orderId");
    }
}
