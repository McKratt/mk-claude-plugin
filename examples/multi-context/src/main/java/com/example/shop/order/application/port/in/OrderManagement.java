package com.example.shop.order.application.port.in;

import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;

/** Every use case of the Order object: one incoming port, one method per use case. */
public interface OrderManagement {

    OrderId placeOrder(PlaceOrderCommand command);

    /** @throws OrderNotFoundException when the order does not exist */
    void cancelOrder(CancelOrderCommand command);

    /** @throws OrderNotFoundException when the order does not exist */
    Order findOrder(FindOrderQuery query);
}
