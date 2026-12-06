package com.example.shop.order.application.port.out;

import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.util.Optional;

public interface OrderFinder {

    /** An absent order is an empty Optional, never null. */
    Optional<Order> findById(OrderId id);
}
