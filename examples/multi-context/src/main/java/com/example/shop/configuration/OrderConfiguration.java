package com.example.shop.configuration;

import com.example.shop.order.application.port.in.OrderManagement;
import com.example.shop.order.application.port.out.InvoiceIssuer;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.application.service.OrderService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OrderConfiguration {

    @Bean
    OrderManagement orderManagement(OrderStore orderStore, InvoiceIssuer invoiceIssuer, Clock clock) {
        return new OrderService(orderStore, invoiceIssuer, clock);
    }
}
