package com.example.shop.application.port.out;

import com.example.shop.domain.Order;
import com.example.shop.domain.OrderId;
import java.util.Optional;

public interface OrderStore {

    void save(Order order);

    /** An absent order is an empty Optional, never null. */
    Optional<Order> findById(OrderId id);
}
