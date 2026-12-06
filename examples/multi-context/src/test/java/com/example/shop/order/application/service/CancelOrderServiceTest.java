package com.example.shop.order.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;

import com.example.shop.order.application.port.in.CancelOrderCommand;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CancelOrderServiceTest {

    @Mock
    private OrderFinder orderFinder;

    @Mock
    private OrderStore orderStore;

    @InjectMocks
    private CancelOrderService service;

    @Test
    void should_save_the_cancelled_order_when_the_order_exists() {
        // Arrange
        var order = Order.place(List.of(new Order.Line("SKU-1", 1)), Instant.parse("2026-01-01T10:00:00Z"));
        given(orderFinder.findById(order.getId())).willReturn(Optional.of(order));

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
        given(orderFinder.findById(id)).willReturn(Optional.empty());

        // Act and assert
        assertThatThrownBy(() -> service.cancelOrder(new CancelOrderCommand(id)))
                .isInstanceOf(OrderNotFoundException.class);
        then(orderStore).should(never()).save(any(Order.class));
    }
}
