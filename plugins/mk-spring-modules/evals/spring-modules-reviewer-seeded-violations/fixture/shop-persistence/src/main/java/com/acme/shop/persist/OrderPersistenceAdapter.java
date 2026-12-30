package com.acme.shop.persist;

import com.acme.shop.domain.Order;
import com.acme.shop.domain.OrderRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class OrderPersistenceAdapter implements OrderRepository {

    private final SpringDataOrderRepository jpa;

    public OrderPersistenceAdapter(SpringDataOrderRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Order save(Order order) {
        jpa.save(new OrderJpaEntity(order.id(), order.customerId(), order.productIds()));
        return order;
    }

    @Override
    public Optional<Order> findById(UUID id) {
        return jpa.findById(id).map(OrderPersistenceAdapter::toDomain);
    }

    private static Order toDomain(OrderJpaEntity entity) {
        var builder = Order.forCustomer(entity.getCustomerId()).withId(entity.getId());
        entity.getProductIds().forEach(builder::product);
        return builder.build();
    }
}
