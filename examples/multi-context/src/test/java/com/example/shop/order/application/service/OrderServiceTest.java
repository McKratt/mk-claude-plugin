package com.example.shop.order.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.mock;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;

import com.example.shop.order.application.port.in.CancelOrderCommand;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.in.PlaceOrderCommand;
import com.example.shop.order.application.port.out.InvoiceIssuer;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final OrderStore orderStore = mock(OrderStore.class);
    private final InvoiceIssuer invoiceIssuer = mock(InvoiceIssuer.class);
    private final OrderService service = new OrderService(orderStore, invoiceIssuer, CLOCK);

    @Test
    void should_save_the_order_with_the_current_instant_when_it_is_placed() {
        var orderId = service.placeOrder(
                new PlaceOrderCommand(List.of(new PlaceOrderCommand.Line("SKU-1", 2))));

        var captor = ArgumentCaptor.forClass(Order.class);
        then(orderStore).should().save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(orderId);
        assertThat(captor.getValue().getPlacedAt()).isEqualTo(NOW);
    }

    @Test
    void should_ask_for_an_invoice_when_the_order_is_placed() {
        service.placeOrder(new PlaceOrderCommand(List.of(new PlaceOrderCommand.Line("SKU-1", 1))));

        then(invoiceIssuer).should().createInvoiceFor(any(Order.class));
    }

    @Test
    void should_save_the_cancelled_order_when_the_order_exists() {
        // Arrange
        var order = Order.place(List.of(new Order.Line("SKU-1", 1)), Instant.parse("2026-01-01T10:00:00Z"));
        given(orderStore.findById(order.getId())).willReturn(Optional.of(order));

        // Act
        service.cancelOrder(new CancelOrderCommand(order.getId()));

        // Assert
        assertThat(order.getStatus()).isEqualTo(Order.Status.CANCELLED);
        then(orderStore).should().save(order);
    }

    @Test
    void should_throw_not_found_and_save_nothing_when_the_order_does_not_exist() {
        // Arrange
        var id = OrderId.newId();
        given(orderStore.findById(id)).willReturn(Optional.empty());

        // Act and assert
        assertThatThrownBy(() -> service.cancelOrder(new CancelOrderCommand(id)))
                .isInstanceOf(OrderNotFoundException.class);
        then(orderStore).should(never()).save(any(Order.class));
    }
}
