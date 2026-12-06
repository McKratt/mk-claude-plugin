package com.acme.shop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;

@IntegrationTest
class ShipOrderIT {

    @MockitoBean
    ShippingClient shippingClient;

    @Autowired
    RestTestClient client;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean_database() {
        jdbcTemplate.execute("delete from orders");
    }

    @Test
    void should_request_a_shipment_when_the_order_is_placed() {
        // Act
        client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"customerId":"c-1"}""")
                .exchange()
                // Assert
                .expectStatus().isCreated();
        assertThat(jdbcTemplate.queryForObject("select count(*) from orders", Integer.class)).isEqualTo(1);
        then(shippingClient).should().requestShipment(any());
    }
}
