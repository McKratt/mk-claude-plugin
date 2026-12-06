package com.example.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

/** The "find an order" use case through the whole stack: real web server and real PostgreSQL (Testcontainers). */
@IntegrationTest
class FindOrderIT {

    record Created(UUID id) {
    }

    @Autowired
    JdbcTemplate jdbcTemplate;

    // Bound to the running server (random port) by @AutoConfigureRestTestClient on @IntegrationTest.
    @Autowired
    RestTestClient client;

    @BeforeEach
    void clean_database() {
        jdbcTemplate.execute("delete from order_lines");
        jdbcTemplate.execute("delete from orders");
    }

    @Test
    void should_return_the_order_when_it_exists() {
        var orderId = placeOrder();

        client.get().uri("/orders/{id}", orderId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(orderId.toString())
                .jsonPath("$.status").isEqualTo("PLACED")
                .jsonPath("$.lines[0].sku").isEqualTo("SKU-1");
    }

    @Test
    void should_answer_a_404_problem_detail_when_the_order_does_not_exist() {
        client.get().uri("/orders/{id}", "00000000-0000-0000-0000-000000000000")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.detail").isEqualTo("Order 00000000-0000-0000-0000-000000000000 not found");
    }

    private UUID placeOrder() {
        var created = client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("{\"lines\":[{\"sku\":\"SKU-1\",\"quantity\":2}]}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Created.class).returnResult().getResponseBody();
        assertThat(created).as("response body").isNotNull();
        return created.id();
    }
}
