package com.acme.shop.application.port.in;

import com.acme.shop.domain.Order;

import java.util.Optional;
import java.util.UUID;

public interface OrderLookup {

    Optional<Order> find(UUID id);
}
