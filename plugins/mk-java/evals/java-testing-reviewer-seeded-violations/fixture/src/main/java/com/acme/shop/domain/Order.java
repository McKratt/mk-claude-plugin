package com.acme.shop.domain;

import java.util.List;

public class Order {

    public enum Status { PLACED, SHIPPED, CANCELLED }

    public record Item(String sku, int quantity) {
        public Item {
            if (quantity <= 0) {
                throw new IllegalArgumentException("quantity must be positive");
            }
        }
    }

    private final String id;
    private final List<Item> items;
    private Status status;

    private Order(String id, List<Item> items, Status status) {
        this.id = id;
        this.items = List.copyOf(items);
        this.status = status;
    }

    public static Order place(String id, List<Item> items) {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("an order needs at least one item");
        }
        return new Order(id, items, Status.PLACED);
    }

    public void ship() {
        if (status == Status.SHIPPED) {
            throw new IllegalStateException("order already shipped");
        }
        status = Status.SHIPPED;
    }

    public void cancel() {
        if (status == Status.SHIPPED) {
            throw new IllegalStateException("a shipped order cannot be cancelled");
        }
        status = Status.CANCELLED;
    }

    public String id() {
        return id;
    }

    public List<Item> items() {
        return items;
    }

    public Status status() {
        return status;
    }
}
