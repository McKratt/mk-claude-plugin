package com.example.shop.order.adapter.out.persistence;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Creates the persistence adapter bean. It implements two outgoing ports (OrderStore and OrderFinder), so the bean
 * is declared with the adapter type and injected by either port. Entities and Spring Data repositories are found
 * by Spring Boot's default scanning from the application package, so they can stay package-private too.
 */
@Configuration(proxyBeanMethods = false)
class OrderPersistenceAdapterConfiguration {

    @Bean
    OrderPersistenceAdapter orderPersistenceAdapter(SpringDataOrderRepository repository) {
        return new OrderPersistenceAdapter(repository);
    }
}
