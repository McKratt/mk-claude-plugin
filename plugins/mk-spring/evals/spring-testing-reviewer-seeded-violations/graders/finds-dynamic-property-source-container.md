---
type: llm
---
The answer reports, as a finding in `OrderPersistenceIT`, that the test declares its own container per class
(`@Testcontainers` / `@Container`) and points Spring at it with `@DynamicPropertySource`, and says it should use the
shared container bean of a `@TestConfiguration` wired by `@ServiceConnection`; naming the
`@IntegrationTest` annotation is not required. A
finding that does not name `OrderPersistenceIT`, or a mention of `@DynamicPropertySource` that is not reported as a
problem, does not pass.
