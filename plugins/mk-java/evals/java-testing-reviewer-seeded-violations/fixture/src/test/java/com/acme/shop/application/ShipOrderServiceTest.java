package com.acme.shop.application;

import com.acme.shop.domain.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class ShipOrderServiceTest {

    @Mock
    private OrderStore orderStore;

    @InjectMocks
    private ShipOrderService shipOrderService;

    @Test
    void should_save_the_shipped_order_when_it_exists() {
        // Arrange
        var order = Order.place("o-1", List.of(new Order.Item("SKU-1", 1)));
        Mockito.when(orderStore.findById("o-1")).thenReturn(Optional.of(order));

        // Act
        shipOrderService.ship("o-1");

        // Assert
        assertThat(order.status()).isEqualTo(Order.Status.SHIPPED);
        Mockito.verify(orderStore).save(order);
    }
}
