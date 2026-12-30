---
name: hexagonal-spring-modules
description: Scaffold or extend a Spring Boot 4 service on Java 25 as a multi-module Maven hexagon in the style of the greetings projects - one module per layer and per adapter (domain, application, rest, persistence, producer, consumer, bootstrap), outgoing ports declared in the domain, no incoming port, Kafka events through a transactional outbox with idempotent consumers. Use when the user wants a multi-module hexagonal service, ports in the domain, or reliable Kafka events in such a service. For a single-module layout with application/port/in and port/out, the mk-spring plugin applies instead.
---

# Hexagonal Spring Boot, one module per layer (Java 25)

The Maven module graph is the architecture: what a module does not depend on, it cannot import.

Every file of a complete, tested service is in [references/templates.md](references/templates.md). Read it before
generating code, and adapt names: do not invent another shape for the outbox, the consumer or the error handling.

## 1. Gather inputs

Ask only for what is missing, in one short message: group ID and base package, the business object and its first use
case, the adapters needed (REST, persistence, Kafka producer, Kafka consumer).

## 2. Modules

| Module              | Holds                                                                        | Depends on (project modules) |
|---------------------|------------------------------------------------------------------------------|------------------------------|
| `<name>-domain`     | aggregates, value objects, commands, events, **every outgoing port**          | none                         |
| `<name>-application`| application services, one per concern                                         | domain                       |
| `<name>-rest`       | controllers, request and response records, mapper                             | application                  |
| `<name>-persistence`| JPA entities and repositories, port implementations, outbox                   | domain                       |
| `<name>-producer`   | outbox relay, Kafka envelope                                                  | domain                       |
| `<name>-consumer`   | Kafka listener, its own copy of the envelope, error handler                   | application                  |
| `<name>-bootstrap`  | `@SpringBootApplication`, `application.yaml`, migrations, topics, `*IT` tests | all                          |

Create only the modules the service needs. Packages are `<base>.domain`, `<base>.application`, `<base>.rest`,
`<base>.persist`, `<base>.message.producer`, `<base>.message.consumer`, and `<base>` for the bootstrap, so that
component scanning finds everything.

Third-party dependencies: `domain` has Lombok and JSpecify only; `application` adds `spring-context` and `spring-tx`.

## 3. Rules

1. **Dependencies point inward** as in the table. An adapter never depends on another adapter.
2. **Outgoing ports live in `domain`**, named by role, without `Port` suffix or `Impl` implementations
   (`GreetingRepository`, `EventEmitter`, `EventOutbox`).
3. **No incoming port.** Controllers and listeners inject the application service class.
4. **An adapter calls the application service, not a port.** `rest` sees `domain` through `application`, so the build
   lets a controller inject a repository: this rule is only held by review.
5. **Application services** carry `@Service`, and `@Transactional` on each method (`readOnly = true` for reads). No
   business rule there.
6. **Domain**: no Spring, no JPA, no Jackson. Aggregates are classes with behavior, built with a hand-written builder
   (`Greeting.of(type).to(name).build()`). Commands and events are records that check their fields; events form a
   `sealed` interface. `@NullMarked` on every `domain` and `application` package.
7. **Lombok** without `@Data`, `@Value` and `@Builder`: copy the `lombok.config` of the templates to the root.
8. **REST**: the command record is the request body when the body holds all of it, otherwise a `*DTO` record that checks
   its fields, so a missing one answers 400. A mapper builds the response records.
9. **Errors** are RFC 9457 `ProblemDetail`, from `@ExceptionHandler` methods in the controller, one specific exception
   each: 400 invalid value, 404 not found, 409 forbidden transition. Never map `IllegalArgumentException` or
   `RuntimeException`. Set `spring.mvc.problemdetails.enabled: true`.
10. **Persistence**: JPA entities stay in the module; a missing reference row throws, it is not skipped. Schema by
    Flyway, `ddl-auto: validate`.
11. **Wiring**: component scan for services, controllers, mapper and persistence adapters; `@Bean` methods in a module's
    `@Configuration` for the producer and consumer. Settings are `@ConfigurationProperties` records.

## 4. Kafka

- **Never send from a use case.** `EventEmitter` is implemented by `persistence`: it writes an outbox row in the
  transaction of the use case, so a rollback publishes nothing and a broker outage loses nothing.
- **The relay** (`producer`, `@Scheduled`) reads `EventOutbox`, sends oldest first with the aggregate id as key, waits
  for the acknowledgement, then marks the row. It stops at the first failure. It runs on one instance only.
- **Delivery is at least once**, so **every consumer is idempotent**: each event has an `eventId`, the application
  service registers it (`INSERT ... ON CONFLICT DO NOTHING`, never `save()`) and acts in the same transaction.
- **The listener is synchronous** and returns after the commit; the container then commits the offset. No manual ack,
  no `@Async`, no subscribe-and-return.
- **Failures**: `ErrorHandlingDeserializer`, a `DefaultErrorHandler` with a short backoff, a declared dead-letter topic,
  unreadable messages not retried. The producer must be able to write `byte[]` to that topic.
- **Wire format**: an envelope `(type, payload)` whose class each side declares for itself; no type headers.

## 5. Testing

Use the `java-testing` skill of the `mk-java` plugin for the general rules. In this layout:

- use case tests in `bootstrap`, named `*IT`, run by failsafe: `@SpringBootTest` on a random port and `RestTestClient`,
  PostgreSQL in a container wired with `@ServiceConnection` (never H2), `@EmbeddedKafka` for the broker;
- clean the tables in `@BeforeEach`; wait for Kafka effects with Awaitility, never `Thread.sleep`;
- a topic created by the application is not in the embedded broker's list: `consumer.subscribe(...)` it;
- plain unit tests for the domain, and for logic a use case test cannot reach (the relay when the broker fails);
- prove the guarantees: rollback publishes nothing, a redelivered event has one effect, an unreadable record is parked;
- no slice test per layer by default.

## 6. Workflow

1. Gather inputs.
2. Existing project: read its POMs first and do not overwrite files. New one: parent POM, `lombok.config`, modules.
3. One vertical slice from the templates: command, aggregate, port, service, adapters, migration, `*IT`.
4. Run `mvn verify` (Docker must be running) and fix failures.
5. Report the modules created and what remains.

To check conformance afterwards, delegate to the `spring-modules-reviewer` agent.
