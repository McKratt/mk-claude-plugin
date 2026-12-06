package com.example.shop.order.application.port.in;

public interface OrderCancellation {

    /** @throws OrderNotFoundException when the order does not exist */
    void cancelOrder(CancelOrderCommand command);
}
