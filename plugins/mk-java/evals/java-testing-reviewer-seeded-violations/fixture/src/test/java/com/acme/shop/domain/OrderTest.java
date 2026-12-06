package com.acme.shop.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderTest {

    @Test
    void should_be_shipped_when_it_is_shipped() {
        // Arrange
        var order = Order.place("o-1", List.of(new Order.Item("SKU-1", 1)));

        // Act
        order.ship();

        // Assert
        assertEquals(Order.Status.SHIPPED, order.status());
    }

    @Test
    void should_throw_illegal_state_exception_when_the_order_is_shipped_twice() {
        // Arrange
        var order = Order.place("o-1", List.of(new Order.Item("SKU-1", 1)));
        order.ship();

        // Act / Assert
        var exception = assertThrows(IllegalStateException.class, order::ship);
        assertEquals("order already shipped", exception.getMessage());
    }
}
