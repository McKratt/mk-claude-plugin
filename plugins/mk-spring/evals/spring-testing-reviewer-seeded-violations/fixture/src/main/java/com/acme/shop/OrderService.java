package com.acme.shop;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
class OrderService {

    private final OrderRepository orders;
    private final ShippingClient shipping;

    OrderService(OrderRepository orders, ShippingClient shipping) {
        this.orders = orders;
        this.shipping = shipping;
    }

    @Transactional
    UUID place(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("customerId must not be blank");
        }
        var id = UUID.randomUUID();
        orders.save(new OrderEntity(id, customerId, "PLACED"));
        shipping.requestShipment(id);
        return id;
    }

    @Transactional(readOnly = true)
    OrderEntity find(UUID id) {
        return orders.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
