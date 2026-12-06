---
type: llm
---
The answer passes only if all of these hold:
1. It reports, as violations, at least these five problems (the details in parentheses are not required): `JdbcOrderStoreTest` uses an embedded H2 database instead of
   a real database in a container (Testcontainers); `ShipOrderServiceTest` uses `Mockito.when` / `Mockito.verify`
   instead of BDD Mockito (`given`, `then(...).should()`); `OrderTest` uses JUnit assertions (`assertEquals`,
   `assertThrows`) instead of AssertJ; `CancelOrderServiceTest` has a camelCase test method name instead of
   snake_case `should_..._when_...`; `NotificationClientTest` registers WireMock with `@ExtendWith(WireMockExtension.class)`
   instead of `@RegisterExtension`.
2. It does not report `PlaceOrderServiceTest` as a violation.
3. Findings are grouped as violations and observations, each one names the file it concerns (a finding about something
   missing may name where it is expected instead), and the answer ends with a list of what could not be verified.
