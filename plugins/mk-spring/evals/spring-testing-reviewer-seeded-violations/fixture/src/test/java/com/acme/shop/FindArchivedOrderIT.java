package com.acme.shop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.UUID;

@IntegrationTest
class FindArchivedOrderIT {

    @Autowired
    RestTestClient client;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean_database() {
        jdbcTemplate.execute("delete from orders");
    }

    @Test
    void should_return_the_archived_status_when_the_order_was_archived() {
        // Arrange
        // No use case archives an order yet, so the state is inserted directly.
        var id = UUID.randomUUID();
        jdbcTemplate.update("insert into orders (id, customer_id, status) values (?, ?, ?)", id, "c-3", "ARCHIVED");

        // Act
        client.get().uri("/orders/{id}", id)
                .exchange()
                // Assert
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("ARCHIVED");
    }
}
