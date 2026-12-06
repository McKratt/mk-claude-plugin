package com.acme.shop;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
class OrderController {

    private final OrderService orders;

    OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping("/orders")
    ResponseEntity<OrderResponse> place(@RequestBody PlaceOrderRequest request) {
        var id = orders.place(request.customerId());
        return ResponseEntity.created(URI.create("/orders/" + id))
                .body(new OrderResponse(id, request.customerId(), "PLACED"));
    }

    @GetMapping("/orders/{id}")
    OrderResponse find(@PathVariable UUID id) {
        var order = orders.find(id);
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getStatus());
    }

    @ExceptionHandler(OrderNotFoundException.class)
    ProblemDetail notFound(OrderNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalid(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    record PlaceOrderRequest(String customerId) {
    }

    record OrderResponse(UUID id, String customerId, String status) {
    }
}
