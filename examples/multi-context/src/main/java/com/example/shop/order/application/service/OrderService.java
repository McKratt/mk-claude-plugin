package com.example.shop.order.application.service;

import com.example.shop.order.application.port.in.CancelOrderCommand;
import com.example.shop.order.application.port.in.FindOrderQuery;
import com.example.shop.order.application.port.in.OrderManagement;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.in.PlaceOrderCommand;
import com.example.shop.order.application.port.out.InvoiceIssuer;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

// Application service: it runs the use cases of one business object and owns their cross-cutting concerns, here the
// transaction. No stereotype annotation: the bean is declared in the domain's file of the configuration package.
// @Transactional goes on the methods, never on the class, so each method chooses its own transaction (read-only or not).
@RequiredArgsConstructor
public class OrderService implements OrderManagement {

    private final OrderStore orderStore;
    private final InvoiceIssuer invoiceIssuer;
    private final Clock clock;

    @Override
    @Transactional
    public OrderId placeOrder(PlaceOrderCommand command) {
        var lines = command.lines().stream()
                .map(line -> new Order.Line(line.sku(), line.quantity()))
                .toList();
        var order = Order.place(lines, clock.instant());
        orderStore.save(order);
        invoiceIssuer.createInvoiceFor(order);
        return order.getId();
    }

    @Override
    @Transactional
    public void cancelOrder(CancelOrderCommand command) {
        var order = load(command.orderId());
        order.cancel();
        orderStore.save(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Order findOrder(FindOrderQuery query) {
        return load(query.orderId());
    }

    private Order load(OrderId id) {
        return orderStore.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
