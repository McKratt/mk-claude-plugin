package com.example.shop.order.adapter.out.persistence;

import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class OrderPersistenceAdapter implements OrderStore, OrderFinder {

    private final SpringDataOrderRepository repository;

    @Override
    public void save(Order order) {
        repository.save(toEntity(order));
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return repository.findById(id.value()).map(OrderPersistenceAdapter::toDomain);
    }

    private static OrderJpaEntity toEntity(Order order) {
        var lines = order.getLines().stream()
                .map(line -> new OrderLineEmbeddable(line.sku(), line.quantity()))
                .toList();
        return new OrderJpaEntity(order.getId().value(), order.getPlacedAt(), order.getStatus().name(), lines);
    }

    private static Order toDomain(OrderJpaEntity entity) {
        var lines = entity.lines.stream()
                .map(line -> new Order.Line(line.sku, line.quantity))
                .toList();
        return Order.restore(new OrderId(entity.id), lines, entity.placedAt, Order.Status.valueOf(entity.status));
    }
}
