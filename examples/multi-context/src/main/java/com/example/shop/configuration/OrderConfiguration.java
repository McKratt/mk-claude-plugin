package com.example.shop.configuration;

import com.example.shop.order.application.port.in.OrderCancellation;
import com.example.shop.order.application.port.in.OrderLookup;
import com.example.shop.order.application.port.in.OrderPlacement;
import com.example.shop.order.application.port.out.InvoiceIssuer;
import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.application.service.CancelOrderService;
import com.example.shop.order.application.service.FindOrderService;
import com.example.shop.order.application.service.PlaceOrderService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OrderConfiguration {

    @Bean
    OrderPlacement orderPlacement(OrderStore orderStore, InvoiceIssuer invoiceIssuer, Clock clock) {
        return new PlaceOrderService(orderStore, invoiceIssuer, clock);
    }

    @Bean
    OrderCancellation orderCancellation(OrderFinder orderFinder, OrderStore orderStore) {
        return new CancelOrderService(orderFinder, orderStore);
    }

    @Bean
    OrderLookup orderLookup(OrderFinder orderFinder) {
        return new FindOrderService(orderFinder);
    }
}
