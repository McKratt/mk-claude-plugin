package com.acme.shop.application;

import com.acme.shop.domain.Order;

import java.util.List;
import java.util.UUID;

public class PlaceOrderService {

    private final OrderStore orderStore;

    public PlaceOrderService(OrderStore orderStore) {
        this.orderStore = orderStore;
    }

    public String placeOrder(List<Order.Item> items) {
        var order = Order.place(UUID.randomUUID().toString(), items);
        orderStore.save(order);
        return order.id();
    }
}
