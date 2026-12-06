package com.acme.shop.adapter.out.persistence;

import com.acme.shop.application.port.out.OrderStore;
import com.acme.shop.domain.Order;

import java.util.Optional;
import java.util.UUID;

public class OrderPersistenceAdapter implements OrderStore {

    private final SpringDataOrderRepository repository;

    public OrderPersistenceAdapter(SpringDataOrderRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(Order order) {
        repository.save(order);
    }

    @Override
    public Optional<Order> findById(UUID id) {
        return repository.findById(id);
    }
}
