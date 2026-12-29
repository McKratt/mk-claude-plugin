package com.example.shop.order.adapter.in.web;

import com.example.shop.order.application.port.in.OrderManagement;
import io.helidon.webserver.http.HttpRules;

public final class OrderWebAdapterConfiguration {

    private OrderWebAdapterConfiguration() {
    }

    /** Registers the web adapters of the order context; they depend on incoming ports only. */
    public static void routing(HttpRules rules, OrderManagement orderManagement) {
        rules.register("/orders", new PlaceOrderController(orderManagement));
    }
}
