package com.acme.shop.adapter.in.web;

import com.acme.shop.application.port.in.PlaceOrderCommand;
import com.acme.shop.application.port.in.PlaceOrderUseCase;
import com.acme.shop.application.service.FindOrderService;
import com.acme.shop.domain.Order;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;
import java.util.UUID;

@RestController
class OrderController {

    private final PlaceOrderUseCase placeOrder;
    private final FindOrderService findOrder;

    OrderController(PlaceOrderUseCase placeOrder, FindOrderService findOrder) {
        this.placeOrder = placeOrder;
        this.findOrder = findOrder;
    }

    @PostMapping("/orders")
    UUID place(@RequestBody PlaceOrderRequest request) {
        return placeOrder.place(new PlaceOrderCommand(request.customerId()));
    }

    @GetMapping("/orders/{id}")
    Optional<Order> find(@PathVariable UUID id) {
        return findOrder.find(id);
    }

    record PlaceOrderRequest(String customerId) {
    }
}
