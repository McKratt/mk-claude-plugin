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

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
@EnableWireMock(@ConfigureWireMock(name = "shipping", baseUrlProperties = "shipping.base-url"))
class PlaceOrderIT {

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
    void should_store_the_order_and_request_a_shipment_when_the_order_is_valid() {
        // Arrange
        shipping.stubFor(WireMock.post(urlEqualTo("/shipments")).willReturn(aResponse().withStatus(202)));

        // Act
        client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"customerId":"c-1"}""")
                .exchange()
                // Assert
                .expectStatus().isCreated();
        assertThat(jdbcTemplate.queryForObject("select count(*) from orders", Integer.class)).isEqualTo(1);
        shipping.verify(1, postRequestedFor(urlEqualTo("/shipments"))
                .withRequestBody(matchingJsonPath("$.orderId", equalTo(storedOrderId()))));
    }

    @Test
    void should_store_nothing_when_the_shipping_api_fails() {
        // Arrange
        shipping.stubFor(WireMock.post(urlEqualTo("/shipments")).willReturn(aResponse().withStatus(503)));

        // Act
        client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"customerId":"c-1"}""")
                .exchange()
                // Assert
                .expectStatus().is5xxServerError();
        assertThat(jdbcTemplate.queryForObject("select count(*) from orders", Integer.class)).isZero();
    }

    @Test
    void should_return_a_problem_detail_when_the_customer_id_is_blank() {
        // Act
        client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"customerId":" "}""")
                .exchange()
                // Assert
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.detail").isEqualTo("customerId must not be blank");
        assertThat(jdbcTemplate.queryForObject("select count(*) from orders", Integer.class)).isZero();
    }

    private String storedOrderId() {
        return jdbcTemplate.queryForObject("select id from orders", String.class);
    }
}
