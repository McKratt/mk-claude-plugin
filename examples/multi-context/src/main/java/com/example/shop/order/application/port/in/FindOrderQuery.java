package com.example.shop.order.application.port.in;

import com.example.shop.common.Preconditions;
import com.example.shop.order.domain.OrderId;

public record FindOrderQuery(OrderId orderId) {

    public FindOrderQuery {
        Preconditions.requireNonNull(orderId, "orderId");
    }
}
