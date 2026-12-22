package com.acme.shop.adapter;

import com.acme.shop.application.OrderStore;
import com.acme.shop.domain.Order;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

public class JdbcOrderStore implements OrderStore {

    private final JdbcTemplate jdbc;

    public JdbcOrderStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(Order order) {
        if (jdbc.update("UPDATE orders SET status = ? WHERE id = ?", order.status().name(), order.id()) == 0) {
            jdbc.update("INSERT INTO orders (id, status) VALUES (?, ?)", order.id(), order.status().name());
        }
    }

    @Override
    public Optional<Order> findById(String id) {
        return jdbc.query("SELECT id, status FROM orders WHERE id = ?",
                (rs, i) -> Order.place(rs.getString("id"), java.util.List.of(new Order.Item("n/a", 1))), id)
                .stream().findFirst();
    }
}
