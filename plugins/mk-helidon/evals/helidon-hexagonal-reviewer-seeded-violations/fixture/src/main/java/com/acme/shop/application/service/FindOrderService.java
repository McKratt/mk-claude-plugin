package com.acme.shop.application.service;

import com.acme.shop.application.port.in.OrderLookup;
import com.acme.shop.application.port.out.OrderStore;
import com.acme.shop.domain.Order;

import java.util.Optional;
import java.util.UUID;

public class FindOrderService implements OrderLookup {

    private final OrderStore orderStore;

    public FindOrderService(OrderStore orderStore) {
        this.orderStore = orderStore;
    }

    @Override
    public Optional<Order> find(UUID id) {
        return orderStore.findById(id);
    }
}
