package com.example.shop.order.application.service;

import com.example.shop.order.application.port.in.CancelOrderCommand;
import com.example.shop.order.application.port.in.OrderCancellation;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class CancelOrderService implements OrderCancellation {

    private final OrderFinder orderFinder;
    private final OrderStore orderStore;

    @Override
    @Transactional
    public void cancelOrder(CancelOrderCommand command) {
        var order = orderFinder.findById(command.orderId())
                .orElseThrow(() -> new OrderNotFoundException(command.orderId()));
        order.cancel();
        orderStore.save(order);
    }
}
