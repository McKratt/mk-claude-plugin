package com.acme.shop.application;

import com.acme.shop.domain.Order;

import java.util.Optional;

public interface OrderStore {

    void save(Order order);

    Optional<Order> findById(String id);
}
