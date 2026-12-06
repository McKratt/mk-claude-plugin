package com.example.shop.order.application.port.in;

import com.example.shop.order.domain.OrderId;

/** Thrown by the incoming ports when the order does not exist. The web adapter maps it to HTTP 404. */
public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(OrderId orderId) {
        super("Order " + orderId.value() + " not found");
    }
}
