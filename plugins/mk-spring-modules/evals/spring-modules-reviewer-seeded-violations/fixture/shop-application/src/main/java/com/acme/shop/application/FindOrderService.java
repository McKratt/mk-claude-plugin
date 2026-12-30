package com.acme.shop.application;

import com.acme.shop.domain.Order;
import com.acme.shop.domain.OrderRepository;
import com.acme.shop.domain.exception.OrderNotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FindOrderService {

    private final OrderRepository orders;

    public FindOrderService(OrderRepository orders) {
        this.orders = orders;
    }

    @Transactional
    public Order find(UUID id) {
        return orders.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
