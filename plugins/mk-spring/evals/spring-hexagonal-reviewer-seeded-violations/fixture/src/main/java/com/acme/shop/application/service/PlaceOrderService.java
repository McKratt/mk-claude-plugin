package com.acme.shop.application.service;

import com.acme.shop.adapter.out.persistence.OrderPersistenceAdapter;
import com.acme.shop.application.port.in.PlaceOrderCommand;
import com.acme.shop.application.port.in.PlaceOrderUseCase;
import com.acme.shop.domain.Order;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PlaceOrderService implements PlaceOrderUseCase {

    private final OrderPersistenceAdapter orderStore;
    private final ApplicationEventPublisher events;

    public PlaceOrderService(OrderPersistenceAdapter orderStore, ApplicationEventPublisher events) {
        this.orderStore = orderStore;
        this.events = events;
    }

    @Override
    @Transactional
    public UUID place(PlaceOrderCommand command) {
        Order order = Order.place(command.customerId());
        orderStore.save(order);
        events.publishEvent(order);
        return order.getId();
    }
}
