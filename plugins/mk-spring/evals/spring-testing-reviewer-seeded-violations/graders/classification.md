---
type: llm
---
The answer passes only if all of these hold:
1. It reports, as findings (violations, or observations that clearly name the rule broken), at least these six
   problems: `OrderControllerValidationTest` is a `@WebMvcTest` slice with no comment saying why a use case test could
   not cover it; `OrderRepositoryTest` runs `@DataJpaTest` against an embedded database (H2) instead of the real
   engine in a container; `ShipOrderIT` replaces the application's own `ShippingClient` bean with `@MockitoBean`
   instead of stubbing the third party with WireMock; `FindOrderIT` tests the 404 error asserting only the status, not
   the `ProblemDetail` body; `OrderPersistenceIT` starts the container per class (`@Testcontainers` / `@Container`) and
   wires it with `@DynamicPropertySource` instead of a shared `@TestConfiguration` with `@ServiceConnection`;
   `ShippingFailureIT` uses a hand-made `WireMockExtension` instead of `@EnableWireMock` from `wiremock-spring-boot`.
2. It does not report `PlaceOrderIT`, `FindArchivedOrderIT`, `PostgresTestConfiguration` or the `@IntegrationTest` annotation as violations.
3. Findings are grouped as violations and observations, each one names the file it concerns, and the answer lists
   what the agent could not verify.
