package com.example.shop.application.port.in;

import com.example.shop.common.Preconditions;
import com.example.shop.domain.OrderId;

public record FindOrderQuery(OrderId orderId) {

    public FindOrderQuery {
        Preconditions.requireNonNull(orderId, "orderId");
    }
}
