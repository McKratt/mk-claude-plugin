package com.acme.shop.application;

import com.acme.shop.domain.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class PlaceOrderServiceTest {

    @Mock
    private OrderStore orderStore;

    @InjectMocks
    private PlaceOrderService placeOrderService;

    @Test
    void should_save_the_order_when_it_is_placed() {
        // Arrange
        var items = List.of(new Order.Item("SKU-1", 2));

        // Act
        var orderId = placeOrderService.placeOrder(items);

        // Assert
        assertThat(orderId).isNotBlank();
        then(orderStore).should().save(argThat(order -> order.id().equals(orderId)));
    }

    @Test
    void should_save_nothing_when_the_order_has_no_item() {
        // Arrange
        List<Order.Item> noItem = List.of();

        // Act / Assert
        assertThatThrownBy(() -> placeOrderService.placeOrder(noItem))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one item");
        then(orderStore).should(never()).save(any(Order.class));
    }
}
