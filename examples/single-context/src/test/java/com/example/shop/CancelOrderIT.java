package com.example.shop;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

/** The "cancel an order" use case through the whole stack: real web server and real PostgreSQL (Testcontainers). */
@IntegrationTest
@EnableWireMock(@ConfigureWireMock(name = "shipping", baseUrlProperties = "shipping.base-url"))
class CancelOrderIT {

    record Created(UUID id) {
    }

    @InjectWireMock("shipping")
    WireMockServer shipping;

    @Autowired
    JdbcTemplate jdbcTemplate;

    // Bound to the running server (random port) by @AutoConfigureRestTestClient on @IntegrationTest.
    @Autowired
    RestTestClient client;

    @BeforeEach
    void clean_database() {
        jdbcTemplate.execute("delete from order_lines");
        jdbcTemplate.execute("delete from orders");
        shipping.stubFor(WireMock.post(urlEqualTo("/shipments")).willReturn(aResponse().withStatus(202)));
    }

    @Test
    void should_cancel_the_order_when_it_is_not_shipped() {
        var orderId = placeOrder();

        client.post().uri("/orders/{id}/cancel", orderId)
                .exchange()
                .expectStatus().isNoContent();

        assertThat(statusOf(orderId)).isEqualTo("CANCELLED");
    }

    @Test
    void should_answer_a_409_problem_detail_and_keep_the_order_when_it_is_already_shipped() {
        var orderId = placeOrder();
        jdbcTemplate.update("update orders set status = 'SHIPPED' where id = ?::uuid", orderId.toString());

        client.post().uri("/orders/{id}/cancel", orderId)
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.detail").isEqualTo("A shipped order cannot be cancelled");

        assertThat(statusOf(orderId)).isEqualTo("SHIPPED");
    }

    @Test
    void should_answer_a_404_problem_detail_when_cancelling_an_order_that_does_not_exist() {
        client.post().uri("/orders/{id}/cancel", "00000000-0000-0000-0000-000000000000")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.detail").isEqualTo("Order 00000000-0000-0000-0000-000000000000 not found");
    }

    private String statusOf(UUID orderId) {
        return jdbcTemplate.queryForObject("select status from orders where id = ?::uuid", String.class,
                orderId.toString());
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
