package com.acme.shop.domain;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record PlaceOrderCommand(UUID customerId, List<String> productIds) {

    public PlaceOrderCommand {
        Objects.requireNonNull(customerId, "customerId");
        productIds = List.copyOf(productIds);
    }
}
