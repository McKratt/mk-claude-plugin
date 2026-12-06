package com.acme.shop;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

@IntegrationTest
@EnableWireMock(@ConfigureWireMock(name = "shipping", baseUrlProperties = "shipping.base-url"))
class FindOrderIT {

    @InjectWireMock("shipping")
    WireMockServer shipping;

    @Autowired
    RestTestClient client;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean_database() {
        jdbcTemplate.execute("delete from orders");
    }

    @Test
    void should_return_the_order_when_it_exists() {
        // Arrange
        shipping.stubFor(WireMock.post(urlEqualTo("/shipments")).willReturn(aResponse().withStatus(202)));
        var location = client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"customerId":"c-1"}""")
                .exchange()
                .returnResult(Void.class)
                .getResponseHeaders().getLocation();

        // Act
        client.get().uri(location)
                .exchange()
                // Assert
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.customerId").isEqualTo("c-1");
    }

    @Test
    void should_return_404_when_the_order_does_not_exist() {
        // Act
        client.get().uri("/orders/{id}", UUID.randomUUID())
                .exchange()
                // Assert
                .expectStatus().isNotFound();
    }
}
