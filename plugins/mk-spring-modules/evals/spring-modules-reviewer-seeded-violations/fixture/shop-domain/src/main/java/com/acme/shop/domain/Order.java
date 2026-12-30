package com.acme.shop.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class Order {

    private final UUID id;
    private final UUID customerId;
    private final List<String> productIds;

    private Order(UUID id, UUID customerId, List<String> productIds) {
        this.id = id;
        this.customerId = customerId;
        this.productIds = List.copyOf(productIds);
    }

    public static Builder forCustomer(UUID customerId) {
        return new Builder(customerId);
    }

    public UUID id() {
        return id;
    }

    public UUID customerId() {
        return customerId;
    }

    public List<String> productIds() {
        return productIds;
    }

    public static final class Builder {

        private final UUID customerId;
        private final List<String> productIds = new ArrayList<>();
        private UUID id = UUID.randomUUID();

        private Builder(UUID customerId) {
            this.customerId = Objects.requireNonNull(customerId, "customerId");
        }

        public Builder withId(UUID id) {
            this.id = Objects.requireNonNull(id, "id");
            return this;
        }

        public Builder product(String productId) {
            if (productId.isBlank()) {
                throw new IllegalArgumentException("product id must not be blank");
            }
            productIds.add(productId);
            return this;
        }

        public Order build() {
            if (productIds.isEmpty()) {
                throw new IllegalStateException("an order needs at least one product");
            }
            return new Order(id, customerId, productIds);
        }
    }
}
