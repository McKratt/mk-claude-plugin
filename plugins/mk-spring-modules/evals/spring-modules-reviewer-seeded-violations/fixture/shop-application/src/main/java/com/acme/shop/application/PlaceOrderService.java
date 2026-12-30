package com.acme.shop.application;

import com.acme.shop.domain.Order;
import com.acme.shop.domain.OrderRepository;
import com.acme.shop.domain.PlaceOrderCommand;
import com.acme.shop.domain.event.EventEmitter;
import com.acme.shop.domain.event.OrderPlaced;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlaceOrderService {

    private final OrderRepository orders;
    private final EventEmitter emitter;

    public PlaceOrderService(OrderRepository orders, EventEmitter emitter) {
        this.orders = orders;
        this.emitter = emitter;
    }

    @Transactional
    public Order place(PlaceOrderCommand command) {
        var builder = Order.forCustomer(command.customerId());
        command.productIds().forEach(builder::product);
        Order order = orders.save(builder.build());
        emitter.emit(OrderPlaced.of(order));
        return order;
    }
}
