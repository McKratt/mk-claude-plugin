# Templates: one vertical slice

Example slice: place an order. Base package `com.example.shop`, bounded context `order`.
Replace names to fit the user's domain. All code targets Java 25 and Spring Boot.
The slice below lives in an application with several bounded contexts (`order`, `billing`), each directly under the
base package. With a single context, the hexagon sits directly in the base package: `com.example.shop.domain`,
`com.example.shop.adapter.in.web`, and so on. In both cases there is one `com.example.shop.common` (utilities usable
anywhere in the application) and one `com.example.shop.configuration` (one file per bounded context, plus the
general configuration).

## Null-safety (JSpecify)

Add `org.jspecify:jspecify` (version managed by the Spring Boot BOM). Mark the domain, service and port packages
(`domain`, `domain/service`, `application/service`, `application/port/in`, `application/port/out`) as
`@NullMarked`, so every type is non-null unless annotated `@Nullable`:

```java
// order/domain/package-info.java
@NullMarked
package com.example.shop.order.domain;

import org.jspecify.annotations.NullMarked;
```

An outgoing port that may find nothing returns `Optional<T>` for the absent value, never `null` (see `OrderFinder`
below). `@Nullable` stays for the rare nullable value that is not the result of a lookup.

## Domain (`order/domain`)

```java
package com.example.shop.order.domain;

import java.util.UUID;

public record OrderId(UUID value) {
    public OrderId {
        java.util.Objects.requireNonNull(value, "value must not be null");
    }

    public static OrderId newId() {
        return new OrderId(UUID.randomUUID());
    }
}
```

```java
package com.example.shop.order.domain;

import java.util.List;
import java.util.Objects;

public final class Order {

    public enum Status { PLACED, SHIPPED, CANCELLED }

    public record Line(String sku, int quantity) {}

    private final OrderId id;
    private final List<Line> lines;
    private Status status;

    private Order(OrderId id, List<Line> lines, Status status) {
        this.id = id;
        this.lines = List.copyOf(lines);
        this.status = status;
    }

    /** Business rule lives here, not in the command. */
    public static Order place(List<Line> lines) {
        Objects.requireNonNull(lines, "lines must not be null");
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("An order needs at least one line");
        }
        return new Order(OrderId.newId(), lines, Status.PLACED);
    }

    /** Re-creates an existing order, for example when loading from persistence. */
    public static Order restore(OrderId id, List<Line> lines, Status status) {
        return new Order(id, lines, Objects.requireNonNull(status, "status must not be null"));
    }

    /** A shipped order can no longer be cancelled. Cancelling a cancelled order changes nothing. */
    public void cancel() {
        if (status == Status.SHIPPED) {
            throw new IllegalStateException("A shipped order cannot be cancelled");
        }
        status = Status.CANCELLED;
    }

    public OrderId id() { return id; }
    public List<Line> lines() { return lines; }
    public Status status() { return status; }
}
```

## Domain service (optional, `order/domain/service`): *not in the examples*

Only when a domain operation does not belong to a single entity or value object, typically when it needs several
aggregates. Plain Java, stateless, named after the operation, no transaction, security or port: the application
service loads the aggregates through its ports, calls the domain service and saves the result. `Customer` below
stands for a second aggregate of the context.

```java
// order/domain/service/LoyaltyDiscount.java
package com.example.shop.order.domain.service;

import com.example.shop.order.domain.Customer;
import com.example.shop.order.domain.Order;

/** Discount rule that needs two aggregates, so it belongs to neither. */
public final class LoyaltyDiscount {

    /** @return the discount in percent: 5 for a customer with at least 10 previous orders, else 0 */
    public int percentFor(Order order, Customer customer) {
        return customer.previousOrderCount() >= 10 && !order.lines().isEmpty() ? 5 : 0;
    }
}
```

## Incoming ports and commands (`order/application/port/in`)

One narrow port per use case: `OrderPlacement` creates, `OrderCancellation` changes the state of an existing order,
`OrderLookup` answers a query.

```java
package com.example.shop.order.application.port.in;

import com.example.shop.order.domain.OrderId;

public interface OrderPlacement {
    OrderId placeOrder(PlaceOrderCommand command);
}
```

```java
package com.example.shop.order.application.port.in;

public interface OrderCancellation {
    /** @throws OrderNotFoundException when the order does not exist */
    void cancelOrder(CancelOrderCommand command);
}
```

```java
package com.example.shop.order.application.port.in;

import com.example.shop.order.domain.Order;

public interface OrderLookup {
    /** @throws OrderNotFoundException when the order does not exist */
    Order findOrder(FindOrderQuery query);
}
```

```java
package com.example.shop.order.application.port.in;

import com.example.shop.order.domain.OrderId;
import java.util.Objects;

public record CancelOrderCommand(OrderId orderId) {
    public CancelOrderCommand {
        Objects.requireNonNull(orderId, "orderId must not be null");
    }
}
```

```java
package com.example.shop.order.application.port.in;

import com.example.shop.order.domain.OrderId;
import java.util.Objects;

public record FindOrderQuery(OrderId orderId) {
    public FindOrderQuery {
        Objects.requireNonNull(orderId, "orderId must not be null");
    }
}
```

`OrderNotFoundException` is the application's way to say "no such order". It sits next to the incoming ports that
throw it, so the web adapter can catch it without touching a service.

```java
package com.example.shop.order.application.port.in;

import com.example.shop.order.domain.OrderId;

public class OrderNotFoundException extends RuntimeException {
    public OrderNotFoundException(OrderId orderId) {
        super("Order " + orderId.value() + " not found");
    }
}
```

```java
package com.example.shop.order.application.port.in;

import java.util.List;
import java.util.Objects;

/** Input model for exactly one use case. Validates itself on construction. */
public record PlaceOrderCommand(List<Line> lines) {

    public PlaceOrderCommand {
        Objects.requireNonNull(lines, "lines must not be null");
        lines = List.copyOf(lines);
    }

    public record Line(String sku, int quantity) {
        public Line {
            Objects.requireNonNull(sku, "sku must not be null");
            if (sku.isBlank()) {
                throw new IllegalArgumentException("sku must not be blank");
            }
            if (quantity <= 0) {
                throw new IllegalArgumentException("quantity must be positive");
            }
        }
    }
}
```

## Outgoing port (`order/application/port/out`)

```java
package com.example.shop.order.application.port.out;

import com.example.shop.order.domain.Order;

public interface OrderStore {
    void save(Order order);
}
```

```java
package com.example.shop.order.application.port.out;

import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.util.Optional;

public interface OrderFinder {
    /** An absent order is an empty Optional, never null. */
    Optional<Order> findById(OrderId id);
}
```

## Application service (`order/application/service`)

```java
package com.example.shop.order.application.service;

import com.example.shop.order.application.port.in.PlaceOrderCommand;
import com.example.shop.order.application.port.in.OrderPlacement;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import org.springframework.transaction.annotation.Transactional;

// Application service: runs the use case and owns its cross-cutting concerns (here the transaction).
// No @Service: the bean is declared in OrderConfiguration. Put @Transactional on methods, never on the class,
// so queries can be read-only.
public class PlaceOrderService implements OrderPlacement {

    private final OrderStore orderStore;

    public PlaceOrderService(OrderStore orderStore) {
        this.orderStore = orderStore;
    }

    @Override
    @Transactional
    public OrderId placeOrder(PlaceOrderCommand command) {
        var lines = command.lines().stream()
                .map(l -> new Order.Line(l.sku(), l.quantity()))
                .toList();
        var order = Order.place(lines);
        orderStore.save(order);
        return order.id();
    }
}
```

State change: load, call the domain behavior, save. The business rule (no cancelling once shipped) stays in `Order`.

```java
package com.example.shop.order.application.service;

import com.example.shop.order.application.port.in.CancelOrderCommand;
import com.example.shop.order.application.port.in.OrderCancellation;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import org.springframework.transaction.annotation.Transactional;

public class CancelOrderService implements OrderCancellation {

    private final OrderFinder orderFinder;
    private final OrderStore orderStore;

    public CancelOrderService(OrderFinder orderFinder, OrderStore orderStore) {
        this.orderFinder = orderFinder;
        this.orderStore = orderStore;
    }

    @Override
    @Transactional
    public void cancelOrder(CancelOrderCommand command) {
        var order = orderFinder.findById(command.orderId())
                .orElseThrow(() -> new OrderNotFoundException(command.orderId()));
        order.cancel();
        orderStore.save(order);
    }
}
```

Query: a read-only transaction on the method.

```java
package com.example.shop.order.application.service;

import com.example.shop.order.application.port.in.FindOrderQuery;
import com.example.shop.order.application.port.in.OrderLookup;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.domain.Order;
import org.springframework.transaction.annotation.Transactional;

public class FindOrderService implements OrderLookup {

    private final OrderFinder orderFinder;

    public FindOrderService(OrderFinder orderFinder) {
        this.orderFinder = orderFinder;
    }

    @Override
    @Transactional(readOnly = true)
    public Order findOrder(FindOrderQuery query) {
        return orderFinder.findById(query.orderId())
                .orElseThrow(() -> new OrderNotFoundException(query.orderId()));
    }
}
```

## Wiring of the bounded context (`configuration/OrderConfiguration`)

Application services carry no stereotype annotation, so each one is declared with a `@Bean` method, in the file of
its bounded context in the single `configuration` package.

```java
package com.example.shop.configuration;

import com.example.shop.order.application.port.in.OrderCancellation;
import com.example.shop.order.application.port.in.OrderLookup;
import com.example.shop.order.application.port.in.OrderPlacement;
import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.application.service.CancelOrderService;
import com.example.shop.order.application.service.FindOrderService;
import com.example.shop.order.application.service.PlaceOrderService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OrderConfiguration {

    @Bean
    OrderPlacement orderPlacement(OrderStore orderStore) {
        return new PlaceOrderService(orderStore);
    }

    @Bean
    OrderCancellation orderCancellation(OrderFinder orderFinder, OrderStore orderStore) {
        return new CancelOrderService(orderFinder, orderStore);
    }

    @Bean
    OrderLookup orderLookup(OrderFinder orderFinder) {
        return new FindOrderService(orderFinder);
    }
}
```

## Web adapter (`order/adapter/in/web`)

```java
package com.example.shop.order.adapter.in.web;

import com.example.shop.order.application.port.in.CancelOrderCommand;
import com.example.shop.order.application.port.in.FindOrderQuery;
import com.example.shop.order.application.port.in.OrderCancellation;
import com.example.shop.order.application.port.in.OrderLookup;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.in.OrderPlacement;
import com.example.shop.order.application.port.in.PlaceOrderCommand;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

// The one stereotype allowed on an adapter: Spring MVC only detects @Controller / @RestController handlers.
@RestController
@RequestMapping("/orders")
class OrderController {

    record Request(List<Line> lines) {
        record Line(String sku, int quantity) {}
    }

    record Response(UUID id) {}

    record OrderResponse(UUID id, String status, List<Request.Line> lines) {}

    private final OrderPlacement orderPlacement;
    private final OrderCancellation orderCancellation;
    private final OrderLookup orderLookup;

    OrderController(OrderPlacement orderPlacement, OrderCancellation orderCancellation, OrderLookup orderLookup) {
        this.orderPlacement = orderPlacement;
        this.orderCancellation = orderCancellation;
        this.orderLookup = orderLookup;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Response place(@RequestBody Request request) {
        var command = new PlaceOrderCommand(
                request.lines().stream()
                        .map(l -> new PlaceOrderCommand.Line(l.sku(), l.quantity()))
                        .toList());
        return new Response(orderPlacement.placeOrder(command).value());
    }

    @GetMapping("/{id}")
    OrderResponse find(@PathVariable("id") UUID id) {
        return toResponse(orderLookup.findOrder(new FindOrderQuery(new OrderId(id))));
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@PathVariable("id") UUID id) {
        orderCancellation.cancelOrder(new CancelOrderCommand(new OrderId(id)));
    }

    private static OrderResponse toResponse(Order order) {
        var lines = order.lines().stream()
                .map(l -> new Request.Line(l.sku(), l.quantity()))
                .toList();
        return new OrderResponse(order.id().value(), order.status().name(), lines);
    }

    /** Self-validating commands throw IllegalArgumentException: answer HTTP 400. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    /** The use case found no such order: HTTP 404. */
    @ExceptionHandler(OrderNotFoundException.class)
    ProblemDetail notFound(OrderNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /** The domain refuses the state change, for example cancelling a shipped order: HTTP 409. */
    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail conflict(IllegalStateException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }
}
```

Keep error mapping as `@ExceptionHandler` methods in the controller: `@RestControllerAdvice` would be a second stereotype.
`spring.mvc.problemdetails.enabled: true` (see `application.yaml` below) makes Spring's own errors (malformed JSON,
unsupported media type...) answer RFC 9457 `ProblemDetail` bodies too, like the handlers above.

## Persistence adapter (`order/adapter/out/persistence`)

```java
package com.example.shop.order.adapter.out.persistence;

import jakarta.persistence.*;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
class OrderJpaEntity {

    @Id
    UUID id;

    String status;

    @ElementCollection
    @CollectionTable(name = "order_lines", joinColumns = @JoinColumn(name = "order_id"))
    List<OrderLineEmbeddable> lines;

    protected OrderJpaEntity() {}

    OrderJpaEntity(UUID id, String status, List<OrderLineEmbeddable> lines) {
        this.id = id;
        this.status = status;
        this.lines = lines;
    }
}
```

```java
package com.example.shop.order.adapter.out.persistence;

import jakarta.persistence.Embeddable;

@Embeddable
class OrderLineEmbeddable {
    String sku;
    int quantity;

    protected OrderLineEmbeddable() {}

    OrderLineEmbeddable(String sku, int quantity) {
        this.sku = sku;
        this.quantity = quantity;
    }
}
```

```java
package com.example.shop.order.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataOrderRepository extends JpaRepository<OrderJpaEntity, UUID> {}
```

```java
package com.example.shop.order.adapter.out.persistence;

import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.util.Optional;

class OrderPersistenceAdapter implements OrderStore, OrderFinder {

    private final SpringDataOrderRepository repository;

    OrderPersistenceAdapter(SpringDataOrderRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(Order order) {
        repository.save(toEntity(order));
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return repository.findById(id.value()).map(OrderPersistenceAdapter::toDomain);
    }

    private static OrderJpaEntity toEntity(Order order) {
        var lines = order.lines().stream()
                .map(l -> new OrderLineEmbeddable(l.sku(), l.quantity()))
                .toList();
        return new OrderJpaEntity(order.id().value(), order.status().name(), lines);
    }

    private static Order toDomain(OrderJpaEntity entity) {
        var lines = entity.lines.stream()
                .map(l -> new Order.Line(l.sku, l.quantity))
                .toList();
        return Order.restore(new OrderId(entity.id), lines, Order.Status.valueOf(entity.status));
    }
}
```

```java
package com.example.shop.order.adapter.out.persistence;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OrderPersistenceAdapterConfiguration {

    // One adapter implements two outgoing ports (OrderStore and OrderFinder): declare the bean with the adapter
    // type, Spring injects it wherever either port is needed.
    @Bean
    OrderPersistenceAdapter orderPersistenceAdapter(SpringDataOrderRepository repository) {
        return new OrderPersistenceAdapter(repository);
    }
}
```

The adapter loads the aggregate inside the transaction opened by the application service, so the lazy `lines`
collection is read before the transaction ends (`spring.jpa.open-in-view: false`).

JPA entities and Spring Data repositories are not stereotype beans: Spring Boot finds them by scanning from the
`@SpringBootApplication` package, so they stay package-private as well.

Move mapping into a dedicated `OrderMapper` class once it grows (add `toDomain` for load ports).

## Persistence adapter with JdbcClient (alternative to the JPA adapter, *not in the examples*)

JPA stays the default. Pick `JdbcClient` (Spring Framework 6.1+) when the schema is simple, you want explicit SQL and
no entity lifecycle. Replace `spring-boot-starter-data-jpa` with `spring-boot-starter-jdbc` (and the JPA test starter
with `spring-boot-starter-jdbc-test`): Spring Boot then auto-configures a `JdbcClient` bean. There is no `@Entity`, no
Spring Data repository and no `ddl-auto`: the schema comes from a migration tool, here the SQL it holds. In Spring
Boot 4 the migration tools have their own starters: `spring-boot-starter-flyway`, plus
`org.flywaydb:flyway-database-postgresql` for PostgreSQL (the version is managed by the Boot BOM), with the script
named `src/main/resources/db/migration/V1__orders.sql`; or `spring-boot-starter-liquibase` for Liquibase.

```sql
create table orders (
    id     uuid primary key,
    status varchar(20) not null
);
create table order_lines (
    order_id uuid not null references orders (id) on delete cascade,
    line_no  int  not null,
    sku      varchar(64) not null,
    quantity int  not null,
    primary key (order_id, line_no)
);
```

The row records are the table shapes, owned by the adapter and package-private. `JdbcClient.query(Class)` maps a
record by its component names, with `snake_case` columns matched to `camelCase` components (`order_id` to
`orderId`).

```java
package com.example.shop.order.adapter.out.persistence;

import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.jdbc.core.simple.JdbcClient;

class OrderPersistenceAdapter implements OrderStore, OrderFinder {

    record OrderRow(UUID id, String status) {}

    record OrderLineRow(UUID orderId, int lineNo, String sku, int quantity) {}

    private final JdbcClient jdbcClient;

    OrderPersistenceAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /** No @Transactional here: the application service method owns the transaction this runs in. */
    @Override
    public void save(Order order) {
        var row = toRow(order);
        // PostgreSQL-specific upsert (INSERT ... ON CONFLICT). Other databases have their own form (MERGE, ...).
        jdbcClient.sql("""
                        insert into orders (id, status) values (:id, :status)
                        on conflict (id) do update set status = excluded.status
                        """)
                .param("id", row.id())
                .param("status", row.status())
                .update();
        // The lines are a value collection of the aggregate: replace them as a whole.
        jdbcClient.sql("delete from order_lines where order_id = :id")
                .param("id", row.id())
                .update();
        for (var line : toLineRows(order)) {
            jdbcClient.sql("""
                            insert into order_lines (order_id, line_no, sku, quantity)
                            values (:orderId, :lineNo, :sku, :quantity)
                            """)
                    .param("orderId", line.orderId())
                    .param("lineNo", line.lineNo())
                    .param("sku", line.sku())
                    .param("quantity", line.quantity())
                    .update();
        }
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return jdbcClient.sql("select id, status from orders where id = :id")
                .param("id", id.value())
                .query(OrderRow.class)
                .optional()
                .map(row -> toDomain(row, loadLines(row.id())));
    }

    /** One query for all the lines of the order: never one query per line. */
    private List<OrderLineRow> loadLines(UUID orderId) {
        return jdbcClient.sql("""
                        select order_id, line_no, sku, quantity from order_lines
                        where order_id = :orderId order by line_no
                        """)
                .param("orderId", orderId)
                .query(OrderLineRow.class)
                .list();
    }

    private static OrderRow toRow(Order order) {
        return new OrderRow(order.id().value(), order.status().name());
    }

    private static List<OrderLineRow> toLineRows(Order order) {
        var lines = order.lines();
        return IntStream.range(0, lines.size())
                .mapToObj(i -> new OrderLineRow(order.id().value(), i, lines.get(i).sku(), lines.get(i).quantity()))
                .toList();
    }

    private static Order toDomain(OrderRow row, List<OrderLineRow> lineRows) {
        var lines = lineRows.stream()
                .map(l -> new Order.Line(l.sku(), l.quantity()))
                .toList();
        return Order.restore(new OrderId(row.id()), lines, Order.Status.valueOf(row.status()));
    }
}
```

```java
package com.example.shop.order.adapter.out.persistence;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

@Configuration(proxyBeanMethods = false)
class OrderPersistenceAdapterConfiguration {

    @Bean
    OrderPersistenceAdapter orderPersistenceAdapter(JdbcClient jdbcClient) {
        return new OrderPersistenceAdapter(jdbcClient);
    }
}
```

Rules that do not change: `@Transactional` stays on the application service methods, never on the adapter, and the
use case integration tests are the same (they clean `order_lines` then `orders`). A load port that returns many orders
reads all their lines with a single `where order_id in (:ids)` query and groups the rows in memory, again avoiding
one query per order.

## Domain events through an outgoing port (*not in the examples*)

The application service announces what happened through an outgoing port named for its role, `OrderEvents`, defined
by the application. The event is a plain record in the domain: no Spring, no framework base class. The application
and the domain never import `ApplicationEventPublisher`: only the adapter does.

```java
// order/domain/OrderCancelled.java
package com.example.shop.order.domain;

public record OrderCancelled(OrderId orderId) {}
```

```java
// order/application/port/out/OrderEvents.java
package com.example.shop.order.application.port.out;

import com.example.shop.order.domain.OrderCancelled;

public interface OrderEvents {
    void publish(OrderCancelled event);
}
```

`CancelOrderService` takes the port and publishes after saving (its `@Bean` method in `OrderConfiguration` and its unit
test get the extra `OrderEvents` argument and mock):

```java
@Override
@Transactional
public void cancelOrder(CancelOrderCommand command) {
    var order = orderFinder.findById(command.orderId())
            .orElseThrow(() -> new OrderNotFoundException(command.orderId()));
    if (order.status() == Order.Status.CANCELLED) {
        return;   // already cancelled: nothing changes, so nothing is saved and no event is published
    }
    order.cancel();
    orderStore.save(order);
    orderEvents.publish(new OrderCancelled(order.id()));
}
```

`Order.cancel()` stays idempotent as in the rest of the templates, so the service checks the status first and a repeated
cancellation does not emit a duplicate event. (The examples have no events: their `cancelOrder` always saves.)

The adapter lives in `order/adapter/out/event`, package-private, created in its own `*AdapterConfiguration` like every
adapter:

```java
package com.example.shop.order.adapter.out.event;

import com.example.shop.order.application.port.out.OrderEvents;
import com.example.shop.order.domain.OrderCancelled;
import org.springframework.context.ApplicationEventPublisher;

class OrderSpringEventAdapter implements OrderEvents {

    private final ApplicationEventPublisher publisher;

    OrderSpringEventAdapter(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(OrderCancelled event) {
        publisher.publishEvent(event);
    }
}
```

```java
package com.example.shop.order.adapter.out.event;

import com.example.shop.order.application.port.out.OrderEvents;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OrderEventAdapterConfiguration {

    @Bean
    OrderEvents orderEvents(ApplicationEventPublisher publisher) {
        return new OrderSpringEventAdapter(publisher);
    }
}
```

A plain `@EventListener` runs immediately, inside the publishing transaction: it sees uncommitted state, and its side
effects (an email sent, a call made) stay even if the transaction later rolls back. When a listener must only react to committed state, bind it to the commit
with `@TransactionalEventListener(phase = AFTER_COMMIT)` (`AFTER_COMMIT` is the default phase). A listener is itself an
adapter (for example `adapter/in/event`, package-private, calling an incoming port of its own context, created by a
`@Bean` method in its `*AdapterConfiguration`; Spring registers its listener methods like those of any bean):

```java
package com.example.shop.order.adapter.in.event;

import com.example.shop.order.application.port.in.NotificationSending;
import com.example.shop.order.application.port.in.SendCancellationNoticeCommand;
import com.example.shop.order.domain.OrderCancelled;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// NotificationSending and its command are a hypothetical use case of the same context.
class OrderCancelledListener {

    private final NotificationSending notificationSending;   // an incoming port

    OrderCancelledListener(NotificationSending notificationSending) {
        this.notificationSending = notificationSending;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(OrderCancelled event) {
        notificationSending.sendCancellationNotice(new SendCancellationNoticeCommand(event.orderId()));
    }
}
```

Two traps of `AFTER_COMMIT`: the event is dropped silently when it is published outside a transaction (set
`fallbackExecution = true` to run it anyway), and the transaction has committed but its resources can still be bound
to the thread, so a use case that writes data from the listener needs its own new transaction
(`@Transactional(propagation = Propagation.REQUIRES_NEW)` on that service method). Events between two bounded contexts
are out of scope here: the consumer would depend on the other context's event type, which rule 8 forbids outside a
`DomainAdapter`.

## Joining two bounded contexts of the application (`DomainAdapter`)

`order` and `billing` are two bounded contexts of the application. After an order is placed, `order` asks `billing`
to create an invoice. `order` never imports anything from `billing` except its incoming port and command,
and only inside its `DomainAdapter`.

Target context `billing`: incoming port and command (`billing/application/port/in`).

```java
package com.example.shop.billing.application.port.in;

public interface InvoiceCreation {
    void createInvoice(CreateInvoiceCommand command);
}
```

```java
package com.example.shop.billing.application.port.in;

import java.util.Objects;
import java.util.UUID;

public record CreateInvoiceCommand(UUID orderId, int itemCount) {
    public CreateInvoiceCommand {
        Objects.requireNonNull(orderId, "orderId must not be null");
        if (itemCount <= 0) {
            throw new IllegalArgumentException("itemCount must be positive");
        }
    }
}
```

Source context `order`: outgoing port, written in `order`'s own language (`order/application/port/out`).

```java
package com.example.shop.order.application.port.out;

import com.example.shop.order.domain.Order;

public interface InvoiceIssuer {
    void createInvoiceFor(Order order);
}
```

Source context `order`: the `DomainAdapter` (`order/adapter/out/billing`). It implements the port, calls the target's
incoming port directly and converts `order` types into the target's command.

```java
package com.example.shop.order.adapter.out.billing;

import com.example.shop.billing.application.port.in.CreateInvoiceCommand;
import com.example.shop.billing.application.port.in.InvoiceCreation;
import com.example.shop.order.domain.Order;
import com.example.shop.order.application.port.out.InvoiceIssuer;

class BillingDomainAdapter implements InvoiceIssuer {

    private final InvoiceCreation invoiceCreation;

    BillingDomainAdapter(InvoiceCreation invoiceCreation) {
        this.invoiceCreation = invoiceCreation;
    }

    @Override
    public void createInvoiceFor(Order order) {
        int itemCount = order.lines().stream().mapToInt(Order.Line::quantity).sum();
        invoiceCreation.createInvoice(new CreateInvoiceCommand(order.id().value(), itemCount));
    }
}
```

```java
package com.example.shop.order.adapter.out.billing;

import com.example.shop.billing.application.port.in.InvoiceCreation;
import com.example.shop.order.application.port.out.InvoiceIssuer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OrderBillingDomainAdapterConfiguration {

    @Bean
    InvoiceIssuer invoiceIssuer(InvoiceCreation invoiceCreation) {
        return new BillingDomainAdapter(invoiceCreation);
    }
}
```

`PlaceOrderService` then takes an `InvoiceIssuer` in its constructor and calls
`invoiceIssuer.createInvoiceFor(order)` after saving. It never sees `billing`.

## Calling another application through its public API (REST example)

`shipping` is another application (a third party here). `order` never imports its classes. It only knows `shipping`'s public API,
here REST, and reaches it through an outgoing port and an adapter. The API could be something else (messaging, gRPC).

```java
package com.example.shop.order.application.port.out;

import com.example.shop.order.domain.Order;

public interface ShipmentRequester {
    void requestShipmentFor(Order order);
}
```

```java
package com.example.shop.order.adapter.out.shipping;

import com.example.shop.order.domain.Order;
import com.example.shop.order.application.port.out.ShipmentRequester;
import java.util.UUID;
import org.springframework.web.client.RestClient;

class ShippingRestAdapter implements ShipmentRequester {

    // Shape of the request expected by the shipping API, owned by this adapter.
    record ShipmentRequest(UUID orderId, int itemCount) {}

    private final RestClient restClient;

    ShippingRestAdapter(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public void requestShipmentFor(Order order) {
        int itemCount = order.lines().stream().mapToInt(Order.Line::quantity).sum();
        restClient.post()
                .uri("/shipments")
                .body(new ShipmentRequest(order.id().value(), itemCount))
                .retrieve()
                .toBodilessEntity();
    }
}
```

```java
package com.example.shop.order.adapter.out.shipping;

import com.example.shop.order.application.port.out.ShipmentRequester;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ShippingProperties.class)
class OrderShippingRestAdapterConfiguration {

    @Bean
    ShipmentRequester shipmentRequester(RestClient.Builder builder, ShippingProperties properties) {
        return new ShippingRestAdapter(builder.baseUrl(properties.baseUrl()).build());
    }
}
```

The settings of the target API are a typed record bound from the `shipping` prefix, owned by the adapter, not
`@Value` strings scattered in configuration classes. It stays package-private like the rest of the adapter package
(Spring Boot binds a package-private record through its canonical constructor).

```java
package com.example.shop.order.adapter.out.shipping;

import java.net.URI;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shipping")
record ShippingProperties(URI baseUrl) {

    ShippingProperties {
        Objects.requireNonNull(baseUrl, "shipping.base-url must be set");
    }
}
```

Always start from the injected, auto-configured `RestClient.Builder` (dependency `spring-boot-starter-restclient`), never
from `RestClient.builder()`, `RestClient.create()` or a raw `java.net.http.HttpClient`. No extra HTTP client library is
needed: Spring Boot then uses the JDK client.

The base URL comes from `application.yaml`:

```yaml
shipping:
  base-url: https://shipping.example.com
```

The path, payload and base URL above are placeholders: use the real contract published by the target application.
Keep the `RestClient` details, error mapping and retries inside this adapter.

As with `InvoiceIssuer`, `PlaceOrderService` takes a `ShipmentRequester` in its constructor and calls
`shipmentRequester.requestShipmentFor(order)` after saving; the use case test below relies on it.

## Architecture test (ArchUnit)

Add `com.tngtech.archunit:archunit-junit5` with test scope, using the latest release from Maven Central.

```java
package com.example.shop;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.GeneralCodingRules;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

@AnalyzeClasses(packages = "com.example.shop", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String[] ORM_AND_JSON = {
            "jakarta.persistence..", "javax.persistence..", "org.hibernate..",
            "org.eclipse.persistence..", "org.mybatis..",
            "com.fasterxml.jackson..", "tools.jackson..", "jakarta.json..", "com.google.gson..", "org.json.."};

    // Lombok (lombok..) and JSpecify (org.jspecify..) are deliberately not forbidden anywhere.
    @ArchTest
    static final ArchRule domainAndApplicationHaveNoOrmOrJson = noClasses()
            .that().resideInAnyPackage("..domain..", "..application..")
            .should().dependOnClassesThat().resideInAnyPackage(ORM_AND_JSON);

    // Bean Validation annotations (@NotNull, @Size...) are not used anywhere: self-validating commands, value objects
    // and entities check their own invariants in their constructors.
    @ArchTest
    static final ArchRule noBeanValidation = noClasses()
            .should().dependOnClassesThat().resideInAnyPackage(
                    "jakarta.validation..", "javax.validation..", "org.hibernate.validator..");

    // The domain (entities, value objects, optional domain services in domain.service) is plain Java:
    // no Spring at all, not even @Transactional, which belongs to the application services.
    @ArchTest
    static final ArchRule domainIsFrameworkFreeAndSelfContained = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..application..", "..adapter..", "org.springframework..");

    // Constructor injection only: no @Autowired, @Value, @Inject or @Resource on a field (test classes are not analyzed).
    @ArchTest
    static final ArchRule noFieldInjection = GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule servicesDoNotUseAdapters = noClasses()
            .that().resideInAPackage("..application.service..")
            .should().dependOnClassesThat().resideInAPackage("..adapter..");

    // Application services own the cross-cutting concerns of a use case: transactions (@Transactional, with its
    // Propagation/Isolation members) and method security (@PreAuthorize, @Secured...). Nothing else from Spring:
    // no @Service or @Component, the services are created by @Bean methods.
    @ArchTest
    static final ArchRule applicationUsesSpringOnlyForCrossCuttingConcerns = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat(
                    resideInAPackage("org.springframework..")
                            .and(not(resideInAnyPackage("org.springframework.transaction.annotation",
                                    "org.springframework.security.access.prepost",
                                    "org.springframework.security.access.annotation"))));

    @ArchTest
    static final ArchRule transactionalIsNeverOnAServiceClass = noClasses()
            .that().resideInAPackage("..application.service..")
            .should().beAnnotatedWith(Transactional.class);

    @ArchTest
    static final ArchRule commonIsIndependent = noClasses()
            .that().resideInAPackage("..common..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..domain..", "..application..", "..adapter..", "com.example.shop..configuration..")
            .allowEmptyShould(true);   // an application may have no common package yet

    @ArchTest
    static final ArchRule applicationDoesNotDependOnAdapters = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..adapter..");

    // Adapters are created in their own @Configuration class: no stereotype (except controllers), package-private.
    @ArchTest
    static final ArchRule adaptersHaveNoSpringStereotype = noClasses()
            .that().resideInAPackage("..adapter..")
            .and().areNotAnnotatedWith(Configuration.class)
            .and().areNotMetaAnnotatedWith(Controller.class)
            .should().beMetaAnnotatedWith(Component.class);

    @ArchTest
    static final ArchRule adaptersArePackagePrivate = classes()
            .that().resideInAPackage("..adapter..")
            .and().areTopLevelClasses()
            .should().notBePublic();

    @ArchTest
    static final ArchRule portsAreInterfaces = classes()
            .that().resideInAPackage("..application.port..")
            .and().areNotAssignableTo(Record.class)
            .and().areNotAssignableTo(Throwable.class)   // OrderNotFoundException sits next to the incoming ports
            .should().beInterfaces();

    // https://www.baeldung.com/java-interface-naming-conventions: noun or adjective, no "I" prefix, no "Impl" suffix.
    @ArchTest
    static final ArchRule interfaceNamesFollowJavaConventions = noClasses()
            .that().areInterfaces()
            .should().haveSimpleNameEndingWith("Port")
            .orShould().haveSimpleNameEndingWith("UseCase")
            .orShould().haveSimpleNameEndingWith("Impl")
            .orShould().haveNameMatching(".*[.]I[A-Z][^.]*");

    @ArchTest
    static final ArchRule noImplSuffixOnClasses = noClasses()
            .should().haveSimpleNameEndingWith("Impl");

    @ArchTest
    static final ArchRule nobodyDependsOnConfigurationClasses = noClasses()
            .should().dependOnClassesThat().areAnnotatedWith(Configuration.class);

    // An adapter reaches the application only through its ports, never through a service class.
    @ArchTest
    static final ArchRule adaptersDoNotUseApplicationServices = noClasses()
            .that().resideInAPackage("..adapter..")
            .should().dependOnClassesThat().resideInAPackage("..application.service..");

    @ArchTest
    static final ArchRule inboundAdaptersDoNotUseOutboundAdapters = noClasses()
            .that().resideInAPackage("..adapter.in..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.out..");

    @ArchTest
    static final ArchRule outboundAdaptersDoNotUseInboundAdapters = noClasses()
            .that().resideInAPackage("..adapter.out..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.in..");

    @ArchTest
    static final ArchRule nothingDependsOnConfiguration = noClasses()
            .that().resideOutsideOfPackage("com.example.shop..configuration..")
            .should().dependOnClassesThat().resideInAPackage("com.example.shop..configuration..");

    // Outgoing HTTP goes through Spring's RestClient (built from the auto-configured RestClient.Builder),
    // never through a raw HTTP client.
    @ArchTest
    static final ArchRule noRawHttpClient = noClasses()
            .should().dependOnClassesThat().resideInAnyPackage("java.net.http..", "org.apache.hc..", "okhttp3..")
            .orShould().dependOnClassesThat().haveFullyQualifiedName("java.net.HttpURLConnection");

    // One pair of rules per source -> target bounded context, for example order -> billing.
    @ArchTest
    static final ArchRule orderReachesBillingOnlyThroughItsDomainAdapter = noClasses()
            .that().resideInAPackage("com.example.shop.order..")
            .and().resideOutsideOfPackage("com.example.shop.order.adapter.out.billing..")
            .should().dependOnClassesThat().resideInAPackage("com.example.shop.billing..");

    @ArchTest
    static final ArchRule orderDomainAdapterUsesOnlyBillingIncomingPorts = classes()
            .that().resideInAPackage("com.example.shop.order.adapter.out.billing..")
            .should().onlyDependOnClassesThat(
                    not(resideInAPackage("com.example.shop.billing.."))
                            .or(resideInAPackage("com.example.shop.billing.application.port.in..")));
}
```

## General configuration (`com.example.shop.configuration`)

```java
package com.example.shop.configuration;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClockConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
```

Place other general `@Configuration` classes here (web, security, serialization), next to the one file per bounded
context (`OrderConfiguration`, `BillingConfiguration`).

## application.yaml: graceful shutdown, virtual threads, problem details

`spring.threads.virtual.enabled: true` runs request handling on virtual threads: the blocking style of the adapters
(JDBC, `RestClient`) then scales without a reactive stack.
`spring.mvc.problemdetails.enabled: true` turns Spring MVC's own errors into RFC 9457 `ProblemDetail` responses,
consistent with the `@ExceptionHandler` methods of the controller.

Graceful is already the Spring Boot 4 default: state it anyway, with its timeout (30s, Spring's default, applied per
shutdown phase). Keep the platform's termination grace period above it: in Kubernetes, the Pod field
`terminationGracePeriodSeconds` (30 by default) is the delay between `SIGTERM` and `SIGKILL`, so raise it (for
example to 45) when the application keeps 30s.
The Hikari pool is a bean: the context closes it after the web server has drained the running requests.

```yaml
# Graceful shutdown (already the Spring Boot 4 default, stated explicitly): on SIGTERM the server stops accepting
# requests and lets running ones complete for at most the lifecycle timeout; the context then closes its beans,
# the Hikari pool among them.
server:
  shutdown: graceful

spring:
  threads:
    virtual:
      enabled: true
  mvc:
    problemdetails:
      enabled: true
  lifecycle:
    timeout-per-shutdown-phase: 30s
```

The test starts the application itself, because it closes the context: closing the cached context of the other
`*IT` tests breaks the Spring TestContext framework ("LifecycleProcessor not initialized").

```java
package com.example.shop;

import static org.assertj.core.api.Assertions.assertThat;

import com.zaxxer.hikari.HikariDataSource;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.context.LifecycleProperties;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.Shutdown;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;

/**
 * Starts the application as main does (real web server on a random port, PostgreSQL in a container), then stops
 * it: the web server shuts down gracefully, then the context closes its beans, the Hikari pool among them. The
 * test owns this context instead of sharing the cached one of the other *IT tests, since it closes it.
 */
class GracefulShutdownIT {

    @Test
    void should_shut_down_gracefully_and_close_the_connection_pool_when_the_application_stops() {
        var context = new SpringApplicationBuilder(ShopApplication.class, PostgresTestConfiguration.class)
                .properties("server.port=0")
                .run();
        var dataSource = context.getBean(HikariDataSource.class);
        assertThat(context.getBean(ServerProperties.class).getShutdown()).isEqualTo(Shutdown.GRACEFUL);
        assertThat(context.getBean(LifecycleProperties.class).getTimeoutPerShutdownPhase())
                .isEqualTo(Duration.ofSeconds(30));
        assertThat(dataSource.isClosed()).isFalse();

        context.close();

        assertThat(dataSource.isClosed()).isTrue();
    }
}
```

## Use case integration test (`*IT`)

Priority test type; the `java-testing` skill (`mk-java` plugin) has the general rules and `spring-testing` (this plugin) the Spring mechanics. Build setup (Maven):
`org.postgresql:postgresql` (runtime), and in test scope `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`,
`spring-boot-starter-data-jpa-test`, `spring-boot-testcontainers`, `org.testcontainers:testcontainers-postgresql` and,
for third-party APIs, `org.wiremock.integrations:wiremock-spring-boot` (WireMock's Spring Boot integration). Failsafe
runs the `*IT` classes in the integration-test phase:

```xml
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-failsafe-plugin</artifactId>
  <executions>
    <execution>
      <goals>
        <goal>integration-test</goal>
        <goal>verify</goal>
      </goals>
    </execution>
  </executions>
</plugin>
```

```java
package com.example.shop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
class PostgresTestConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {   // org.testcontainers.postgresql.PostgreSQLContainer
        return new PostgreSQLContainer("postgres:17-alpine");
    }
}

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PostgresTestConfiguration.class)
@interface IntegrationTest {
}
```

```java
package com.example.shop;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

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

@IntegrationTest
@EnableWireMock(@ConfigureWireMock(name = "shipping", baseUrlProperties = "shipping.base-url"))
class PlaceOrderIT {

    // Random port; the base URL is published as the property shipping.base-url (read by the adapter configuration).
    @InjectWireMock("shipping")
    WireMockServer shipping;

    // Bound to the running server (random port) by @AutoConfigureRestTestClient on @IntegrationTest.
    @Autowired
    RestTestClient client;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean_database() {
        jdbcTemplate.execute("delete from order_lines");
        jdbcTemplate.execute("delete from orders");
    }

    @Test
    void should_store_the_order_and_request_a_shipment_when_the_order_is_valid() {
        shipping.stubFor(WireMock.post(urlEqualTo("/shipments")).willReturn(aResponse().withStatus(202)));

        client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("{\"lines\":[{\"sku\":\"SKU-1\",\"quantity\":2}]}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.id").isNotEmpty();
        assertThat(jdbcTemplate.queryForObject("select count(*) from orders", Integer.class)).isEqualTo(1);
        shipping.verify(1, postRequestedFor(urlEqualTo("/shipments"))
                .withRequestBody(matchingJsonPath("$.itemCount", equalTo("2"))));
    }

    @Test
    void should_store_nothing_when_the_shipping_api_fails() {
        shipping.stubFor(WireMock.post(urlEqualTo("/shipments")).willReturn(aResponse().withStatus(503)));

        client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("{\"lines\":[{\"sku\":\"SKU-1\",\"quantity\":1}]}")
                .exchange()
                .expectStatus().is5xxServerError();
        assertThat(jdbcTemplate.queryForObject("select count(*) from orders", Integer.class)).isZero();
    }
}
```

The state change and the query each get their own `*IT`, through the same real entry point. Cover 204 and the stored
status, 409 for an order that is already shipped (put it in that state with a SQL update, since the example has no
shipping flow) and 404 for an unknown order. Assert the `ProblemDetail` body of the errors, not only the status.

```java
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

@IntegrationTest
@EnableWireMock(@ConfigureWireMock(name = "shipping", baseUrlProperties = "shipping.base-url"))
class CancelOrderIT {

    record Created(UUID id) {}

    @InjectWireMock("shipping")
    WireMockServer shipping;

    @Autowired
    RestTestClient client;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean_database_and_stub_shipping() {
        jdbcTemplate.execute("delete from order_lines");
        jdbcTemplate.execute("delete from orders");
        shipping.stubFor(WireMock.post(urlEqualTo("/shipments")).willReturn(aResponse().withStatus(202)));
    }

    @Test
    void should_cancel_the_order_when_it_is_not_shipped() {
        var orderId = placeOrder();

        client.post().uri("/orders/{id}/cancel", orderId).exchange().expectStatus().isNoContent();

        assertThat(statusOf(orderId)).isEqualTo("CANCELLED");
    }

    @Test
    void should_answer_a_409_problem_detail_when_the_order_is_already_shipped() {
        var orderId = placeOrder();
        jdbcTemplate.update("update orders set status = 'SHIPPED' where id = ?::uuid", orderId.toString());

        client.post().uri("/orders/{id}/cancel", orderId).exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.detail").isEqualTo("A shipped order cannot be cancelled");
        assertThat(statusOf(orderId)).isEqualTo("SHIPPED");
    }

    @Test
    void should_answer_a_404_problem_detail_when_the_order_does_not_exist() {
        client.post().uri("/orders/{id}/cancel", "00000000-0000-0000-0000-000000000000").exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.detail").isEqualTo("Order 00000000-0000-0000-0000-000000000000 not found");
    }

    private UUID placeOrder() {
        var created = client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("{\"lines\":[{\"sku\":\"SKU-1\",\"quantity\":2}]}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Created.class).returnResult().getResponseBody();
        return created.id();
    }

    private String statusOf(UUID orderId) {
        return jdbcTemplate.queryForObject("select status from orders where id = ?::uuid", String.class,
                orderId.toString());
    }
}
```

```java
package com.example.shop;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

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

@IntegrationTest
@EnableWireMock(@ConfigureWireMock(name = "shipping", baseUrlProperties = "shipping.base-url"))
class FindOrderIT {

    record Created(UUID id) {}

    @InjectWireMock("shipping")
    WireMockServer shipping;

    @Autowired
    RestTestClient client;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clean_database_and_stub_shipping() {
        jdbcTemplate.execute("delete from order_lines");
        jdbcTemplate.execute("delete from orders");
        shipping.stubFor(WireMock.post(urlEqualTo("/shipments")).willReturn(aResponse().withStatus(202)));
    }

    @Test
    void should_return_the_order_when_it_exists() {
        var orderId = placeOrder();

        client.get().uri("/orders/{id}", orderId).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(orderId.toString())
                .jsonPath("$.status").isEqualTo("PLACED")
                .jsonPath("$.lines[0].sku").isEqualTo("SKU-1");
    }

    @Test
    void should_answer_a_404_problem_detail_when_the_order_does_not_exist() {
        client.get().uri("/orders/{id}", "00000000-0000-0000-0000-000000000000").exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.detail").isEqualTo("Order 00000000-0000-0000-0000-000000000000 not found");
    }

    private UUID placeOrder() {
        var created = client.post().uri("/orders").contentType(MediaType.APPLICATION_JSON)
                .body("{\"lines\":[{\"sku\":\"SKU-1\",\"quantity\":2}]}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Created.class).returnResult().getResponseBody();
        return created.id();
    }
}
```

The runnable, CI-validated versions are `examples/single-context` (WireMock) and `examples/multi-context` (two contexts through one HTTP call) in the McKratt/mk-claude-plugin repository. They differ from these templates only by simplifications made here: no `Clock`/`placedAt` on `Order`, plain Java instead of Lombok accessors and `common.Preconditions`, and `Order.restore(id, lines, status)` without `placedAt`.

## Test examples

Unit tests follow the `java-testing` skill (`mk-java` plugin): AssertJ assertions and BDD Mockito notation.

Service test with a mocked outgoing port:

```java
package com.example.shop.order.application.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;

import com.example.shop.order.domain.Order;
import com.example.shop.order.application.port.in.PlaceOrderCommand;
import com.example.shop.order.application.port.out.OrderStore;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PlaceOrderServiceTest {

    @Mock
    private OrderStore orderStore;

    @InjectMocks
    private PlaceOrderService service;

    @Test
    void should_save_the_order_when_it_is_placed() {
        service.placeOrder(new PlaceOrderCommand(List.of(new PlaceOrderCommand.Line("SKU-1", 2))));

        then(orderStore).should().save(any(Order.class));
    }
}
```

Service test for the state change and the missing order:

```java
package com.example.shop.order.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;

import com.example.shop.order.application.port.in.CancelOrderCommand;
import com.example.shop.order.application.port.in.OrderNotFoundException;
import com.example.shop.order.application.port.out.OrderFinder;
import com.example.shop.order.application.port.out.OrderStore;
import com.example.shop.order.domain.Order;
import com.example.shop.order.domain.OrderId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CancelOrderServiceTest {

    @Mock
    private OrderFinder orderFinder;

    @Mock
    private OrderStore orderStore;

    @InjectMocks
    private CancelOrderService service;

    @Test
    void should_save_the_cancelled_order_when_the_order_exists() {
        // Arrange
        var order = Order.place(List.of(new Order.Line("SKU-1", 1)));
        given(orderFinder.findById(order.id())).willReturn(Optional.of(order));

        // Act
        service.cancelOrder(new CancelOrderCommand(order.id()));

        // Assert
        assertThat(order.status()).isEqualTo(Order.Status.CANCELLED);
        then(orderStore).should().save(order);
    }

    @Test
    void should_throw_not_found_and_save_nothing_when_the_order_does_not_exist() {
        // Arrange
        var id = OrderId.newId();
        given(orderFinder.findById(id)).willReturn(Optional.empty());

        // Act and assert
        assertThatThrownBy(() -> service.cancelOrder(new CancelOrderCommand(id)))
                .isInstanceOf(OrderNotFoundException.class);
        then(orderStore).should(never()).save(any(Order.class));
    }
}
```

Domain test for the rule (no Spring, no mock):

```java
package com.example.shop.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTest {

    @Test
    void should_refuse_to_cancel_when_the_order_is_already_shipped() {
        var order = Order.restore(OrderId.newId(), List.of(new Order.Line("SKU-1", 1)), Order.Status.SHIPPED);

        assertThatThrownBy(order::cancel).isInstanceOf(IllegalStateException.class);
        assertThat(order.status()).isEqualTo(Order.Status.SHIPPED);
    }
}
```

Command validation test:

```java
package com.example.shop.order.application.port.in;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PlaceOrderCommandTest {

    @Test
    void should_reject_the_line_when_quantity_is_not_positive() {
        assertThatThrownBy(() -> new PlaceOrderCommand.Line("SKU-1", 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("quantity must be positive");
    }
}
```
