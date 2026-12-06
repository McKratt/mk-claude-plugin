package com.acme.shop;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "orders")
class OrderEntity {

    @Id
    private UUID id;
    private String customerId;
    private String status;

    protected OrderEntity() {
    }

    OrderEntity(UUID id, String customerId, String status) {
        this.id = id;
        this.customerId = customerId;
        this.status = status;
    }

    UUID getId() {
        return id;
    }

    String getCustomerId() {
        return customerId;
    }

    String getStatus() {
        return status;
    }
}
