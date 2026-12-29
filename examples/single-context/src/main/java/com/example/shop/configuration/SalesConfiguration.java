package com.example.shop.configuration;

import com.example.shop.application.port.in.OrderManagement;
import com.example.shop.application.port.out.ShipmentRequester;
import com.example.shop.application.port.out.OrderStore;
import com.example.shop.application.service.OrderService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SalesConfiguration {

    @Bean
    OrderManagement orderManagement(OrderStore orderStore, ShipmentRequester shipmentRequester, Clock clock) {
        return new OrderService(orderStore, shipmentRequester, clock);
    }
}
