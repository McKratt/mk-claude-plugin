package com.example.shop.application.port.in;

import com.example.shop.domain.OrderId;

/** Every use case of the Order object: one incoming port, one method per use case. */
public interface OrderManagement {

    OrderId placeOrder(PlaceOrderCommand command);
}
