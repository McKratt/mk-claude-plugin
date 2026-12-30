package com.acme.shop.rest;

import com.acme.shop.application.FindOrderService;
import com.acme.shop.application.PlaceOrderService;
import com.acme.shop.domain.OrderRepository;
import com.acme.shop.domain.PlaceOrderCommand;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final PlaceOrderService placeOrder;
    private final FindOrderService findOrder;
    private final OrderRepository orders;

    public OrderController(PlaceOrderService placeOrder, FindOrderService findOrder, OrderRepository orders) {
        this.placeOrder = placeOrder;
        this.findOrder = findOrder;
        this.orders = orders;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@RequestBody PlaceOrderCommand command) {
        return OrderResponse.of(placeOrder.place(command));
    }

    @GetMapping("/{id}")
    public OrderResponse read(@PathVariable UUID id) {
        return OrderResponse.of(findOrder.find(id));
    }

    @GetMapping("/{id}/exists")
    public boolean exists(@PathVariable UUID id) {
        return orders.findById(id).isPresent();
    }
}
