package com.acme.shop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.contract.wiremock.AutoConfigureWireMock;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
@AutoConfigureWireMock(port = 0)
@TestPropertySource(properties = "shipping.base-url=http://localhost:${wiremock.server.port}")
class ShippingFailureIT {

    @Autowired
    RestTestClient client;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean_database() {
        jdbcTemplate.execute("delete from orders");
    }

    @Test
    void should_store_nothing_when_the_shipping_api_is_down() {
        // Arrange
        stubFor(post(urlEqualTo("/shipments")).willReturn(serverError()));

        // Act
        client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"customerId":"c-1"}""")
                .exchange()
                // Assert
                .expectStatus().is5xxServerError();
        assertThat(jdbcTemplate.queryForObject("select count(*) from orders", Integer.class)).isZero();
    }
}
