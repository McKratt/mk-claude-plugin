package com.acme.shop.application;

public class CancelOrderService {

    private final OrderStore orderStore;

    public CancelOrderService(OrderStore orderStore) {
        this.orderStore = orderStore;
    }

    public void cancel(String orderId) {
        var order = orderStore.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("unknown order " + orderId));
        order.cancel();
        orderStore.save(order);
    }
}
