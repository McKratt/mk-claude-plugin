package com.example.shop.application.port.in;

import com.example.shop.domain.Order;

public interface OrderLookup {

    /** @throws OrderNotFoundException when the order does not exist */
    Order findOrder(FindOrderQuery query);
}
