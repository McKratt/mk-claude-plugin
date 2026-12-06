package com.acme.shop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// A slice: the query below has many edge cases that a use case test would reach only through a lot of requests.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class OrderRepositoryTest {

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void should_find_the_placed_orders_of_a_customer_when_other_statuses_exist() {
        // Arrange
        orderRepository.save(new OrderEntity(UUID.randomUUID(), "c-1", "PLACED"));
        orderRepository.save(new OrderEntity(UUID.randomUUID(), "c-1", "SHIPPED"));

        // Act
        var found = orderRepository.findByCustomerIdAndStatus("c-1", "PLACED");

        // Assert
        assertThat(found).hasSize(1);
    }
}
