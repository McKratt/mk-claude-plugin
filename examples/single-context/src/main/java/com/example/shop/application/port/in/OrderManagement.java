package com.example.shop.application.port.in;

import com.example.shop.domain.Order;
import com.example.shop.domain.OrderId;

/** Every use case of the Order object: one incoming port, one method per use case. */
public interface OrderManagement {

    OrderId placeOrder(PlaceOrderCommand command);

    /** @throws OrderNotFoundException when the order does not exist */
    void cancelOrder(CancelOrderCommand command);

    /** @throws OrderNotFoundException when the order does not exist */
    Order findOrder(FindOrderQuery query);
}
