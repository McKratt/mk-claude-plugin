package com.acme.shop.application;

import com.acme.shop.domain.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class CancelOrderServiceTest {

    @Mock
    private OrderStore orderStore;

    @InjectMocks
    private CancelOrderService cancelOrderService;

    @Test
    void shouldSaveTheCancelledOrderWhenItExists() {
        // Arrange
        var order = Order.place("o-1", List.of(new Order.Item("SKU-1", 1)));
        given(orderStore.findById("o-1")).willReturn(Optional.of(order));

        // Act
        cancelOrderService.cancel("o-1");

        // Assert
        assertThat(order.status()).isEqualTo(Order.Status.CANCELLED);
        then(orderStore).should().save(order);
    }
}
