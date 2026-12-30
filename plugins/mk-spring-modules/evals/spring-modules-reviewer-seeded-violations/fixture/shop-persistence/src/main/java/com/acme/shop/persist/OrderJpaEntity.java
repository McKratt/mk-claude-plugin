package com.acme.shop.persist;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
class OrderJpaEntity {

    @Id
    private UUID id;
    private UUID customerId;

    @ElementCollection
    private List<String> productIds;

    protected OrderJpaEntity() {
    }

    OrderJpaEntity(UUID id, UUID customerId, List<String> productIds) {
        this.id = id;
        this.customerId = customerId;
        this.productIds = productIds;
    }

    UUID getId() {
        return id;
    }

    UUID getCustomerId() {
        return customerId;
    }

    List<String> getProductIds() {
        return productIds;
    }
}
