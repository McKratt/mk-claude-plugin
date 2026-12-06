package com.example.shop.configuration;

import com.example.shop.application.port.in.OrderCancellation;
import com.example.shop.application.port.in.OrderLookup;
import com.example.shop.application.port.in.OrderPlacement;
import com.example.shop.application.port.out.OrderFinder;
import com.example.shop.application.port.out.OrderStore;
import com.example.shop.application.port.out.ShipmentRequester;
import com.example.shop.application.service.CancelOrderService;
import com.example.shop.application.service.FindOrderService;
import com.example.shop.application.service.PlaceOrderService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SalesConfiguration {

    @Bean
    OrderPlacement orderPlacement(OrderStore orderStore, ShipmentRequester shipmentRequester, Clock clock) {
        return new PlaceOrderService(orderStore, shipmentRequester, clock);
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
