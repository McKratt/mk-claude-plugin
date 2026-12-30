# Examples

Runnable projects (Spring Boot on Java 25, Helidon on Java 27) that follow the hexagonal skills of the `mk-spring`, `mk-spring-modules` and `mk-helidon` plugins. The single-context, multi-context and Helidon projects also check their architecture with ArchUnit.

| Project | Skill | Shows |
| --- | --- | --- |
| `single-context/` | `hexagonal-spring` | Spring Boot 4.1. One bounded context (sales): the hexagon sits directly in `com.example.shop`. |
| `multi-context/` | `hexagonal-spring` | Spring Boot 4.1. Contexts `order` and `billing` directly under `com.example.shop`, joined by `BillingDomainAdapter` (rule 8 of `hexagonal-spring`). |
| `multi-module/` | `hexagonal-spring-modules` | Spring Boot 4.2. The `greetings` service as one Maven module per layer and per adapter (`greetings-domain`, `-application`, `-rest`, `-persistence`, `-producer`, `-consumer`, `-bootstrap`): outgoing ports in the domain, Kafka events through a transactional outbox. |
| `helidon-single-context/` | `hexagonal-helidon` | Helidon 27. The same use case, one bounded context, wired by hand without a container: JDBC on a HikariCP pool + Flyway, WebClient, transactions through the `TransactionRunner` port. |
| `helidon-multi-context/` | `hexagonal-helidon` | Helidon 27. Contexts `order` and `billing` directly under `com.example.shop`, joined by `BillingDomainAdapter`, one schema per context, one transaction shared through `common/persistence/DbTransactions` (`OrderToInvoiceIT` proves the rollback across contexts). |

## Run

Requires JDK 25 for the Spring projects and JDK 27 for the Helidon ones, Maven 3.10+ (enforced by maven-enforcer) and a running Docker daemon (Testcontainers starts PostgreSQL).

```bash
cd examples/single-context   # or multi-context, multi-module, helidon-single-context, helidon-multi-context
mvn verify
# Helidon projects, if your default JDK is older (mise): mise exec java@temurin-27 -- mvn verify
```

Two kinds of tests, two Maven phases:

- `*Test` (surefire, `test` phase): fast tests without a web server, namely the domain and service unit tests and the ArchUnit rules.
- `*IT` (failsafe, `integration-test` phase): tests that start the web server and test a whole use
  case against a real PostgreSQL in a container (Testcontainers): `@SpringBootTest` in the Spring projects, `@ServerTest`
  in the Helidon one. `single-context` and `helidon-single-context` also replace the third-party shipping API with
  WireMock (`PlaceOrderIT`).

`ArchitectureRulesDetectViolationsTest` feeds deliberately bad fixture classes (in test sources, package `archfixtures`)
to the rules, so a rule that silently stops matching makes the build fail.

## Lombok

Each project has a `lombok.config` that turns `@Builder`, `@Data` and `@Value` into compile errors
(`lombok.<feature>.flagUsage = error`). Check it with:

```bash
examples/verify-lombok-ban.sh
```

## Status

The CI workflow `.github/workflows/examples.yml` runs the five projects and the Lombok check.
