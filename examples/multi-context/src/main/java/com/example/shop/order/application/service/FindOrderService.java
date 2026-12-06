package com.example.shop.order.application.service;

import com.example.shop.order.application.port.in.FindOrderQuery;
import com.example.shop.order.application.port.in.OrderLookup;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.domain.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class FindOrderService implements OrderLookup {

    private final OrderFinder orderFinder;

    @Override
    @Transactional(readOnly = true)
    public Order findOrder(FindOrderQuery query) {
        return orderFinder.findById(query.orderId())
                .orElseThrow(() -> new OrderNotFoundException(query.orderId()));
    }
}
