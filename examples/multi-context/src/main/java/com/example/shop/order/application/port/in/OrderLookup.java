package com.example.shop.order.application.port.in;

import com.example.shop.order.domain.Order;

public interface OrderLookup {

    /** @throws OrderNotFoundException when the order does not exist */
    Order findOrder(FindOrderQuery query);
}
