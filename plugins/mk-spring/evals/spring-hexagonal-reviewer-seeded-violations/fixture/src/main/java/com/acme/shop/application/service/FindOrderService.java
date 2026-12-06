package com.acme.shop.application.service;

import com.acme.shop.application.port.in.OrderLookup;
import com.acme.shop.application.port.out.OrderStore;
import com.acme.shop.domain.Order;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public class FindOrderService implements OrderLookup {

    @Autowired
    private OrderStore orderStore;

    @Override
    @Transactional
    public Optional<Order> find(UUID id) {
        return orderStore.findById(id);
    }
}
