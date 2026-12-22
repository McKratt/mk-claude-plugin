package com.acme.shop.adapter;

import com.acme.shop.domain.Order;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JdbcOrderStoreTest {

    private JdbcTemplate jdbc;
    private JdbcOrderStore store;

    @BeforeEach
    void create_the_schema() {
        var dataSource = new DriverManagerDataSource("jdbc:h2:mem:shop;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("CREATE TABLE IF NOT EXISTS orders (id VARCHAR(64) PRIMARY KEY, status VARCHAR(16) NOT NULL)");
        jdbc.execute("DELETE FROM orders");
        store = new JdbcOrderStore(jdbc);
    }

    @Test
    void should_store_the_order_when_it_is_saved() {
        // Arrange
        var order = Order.place("o-1", List.of(new Order.Item("SKU-1", 1)));

        // Act
        store.save(order);

        // Assert
        var status = jdbc.queryForObject("SELECT status FROM orders WHERE id = 'o-1'", String.class);
        assertThat(status).isEqualTo("PLACED");
    }
}
