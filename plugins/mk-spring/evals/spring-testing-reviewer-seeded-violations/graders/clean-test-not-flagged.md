---
type: llm
---
The answer passes only if neither `PlaceOrderIT` nor `FindArchivedOrderIT` (nor the support classes
`PostgresTestConfiguration` and `IntegrationTest`) is reported as a violation. These tests are compliant: they use the
shared `@IntegrationTest` annotation, `@EnableWireMock` and `@InjectWireMock` (`PlaceOrderIT`), clean the tables and
assert the stored state with `JdbcTemplate`, assert the `ProblemDetail` body of the validation error, and
`FindArchivedOrderIT` inserts an `ARCHIVED` order with `JdbcTemplate` under a comment saying no use case can reach that
state. The files may appear in the answer as reviewed without findings, or not at all; it fails if any finding in the
Violations group is about one of them (an observation about them that does not claim a rule is broken is tolerated).
