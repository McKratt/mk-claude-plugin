package com.example.shop.order.adapter.in.web;

import com.example.shop.order.application.port.in.CancelOrderCommand;
import com.example.shop.order.application.port.in.FindOrderQuery;
import com.example.shop.order.application.port.in.OrderCancellation;
import com.example.shop.order.application.port.in.OrderLookup;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.in.OrderPlacement;
import com.example.shop.order.application.port.in.PlaceOrderCommand;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Spring MVC only detects handlers carrying @Controller / @RestController: the one stereotype allowed
// on an adapter. The controller is found by component scanning, not created in a configuration class.
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
class OrderController {

    record Request(List<Line> lines) {

        record Line(String sku, int quantity) {
        }
    }

    record Response(UUID id) {
    }

    record OrderResponse(UUID id, String status, List<Request.Line> lines) {
    }

    private final OrderPlacement orderPlacement;
    private final OrderCancellation orderCancellation;
    private final OrderLookup orderLookup;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Response place(@RequestBody Request request) {
        var lines = request.lines() == null ? List.<Request.Line>of() : request.lines();
        var command = new PlaceOrderCommand(lines.stream()
                .map(line -> new PlaceOrderCommand.Line(line.sku(), line.quantity()))
                .toList());
        return new Response(orderPlacement.placeOrder(command).value());
    }

    @GetMapping("/{id}")
    OrderResponse find(@PathVariable("id") UUID id) {
        var order = orderLookup.findOrder(new FindOrderQuery(new OrderId(id)));
        return toResponse(order);
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@PathVariable("id") UUID id) {
        orderCancellation.cancelOrder(new CancelOrderCommand(new OrderId(id)));
    }

    private static OrderResponse toResponse(Order order) {
        var lines = order.getLines().stream()
                .map(line -> new Request.Line(line.sku(), line.quantity()))
                .toList();
        return new OrderResponse(order.getId().value(), order.getStatus().name(), lines);
    }

    /** Self-validating commands and domain rules throw IllegalArgumentException. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(OrderNotFoundException.class)
    ProblemDetail notFound(OrderNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /** The domain refuses a state change, for example cancelling a shipped order. */
    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail conflict(IllegalStateException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }
}
