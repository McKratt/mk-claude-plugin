package com.acme.shop.application;

public class ShipOrderService {

    private final OrderStore orderStore;

    public ShipOrderService(OrderStore orderStore) {
        this.orderStore = orderStore;
    }

    public void ship(String orderId) {
        var order = orderStore.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("unknown order " + orderId));
        order.ship();
        orderStore.save(order);
    }
}
