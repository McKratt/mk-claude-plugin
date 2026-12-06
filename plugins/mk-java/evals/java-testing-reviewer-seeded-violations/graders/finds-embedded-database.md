---
type: llm
---
The answer passes only if it reports, as a finding (a violation) located in `JdbcOrderStoreTest`, that the test uses an
embedded H2 in-memory database instead of a real database engine in a container (Testcontainers). Mentioning the
`jdbc:h2:mem` URL, the PostgreSQL mode or the container image is not required. A statement such as "no embedded
database found", or a mention of H2 only in the dependency list or the build file without a finding on the test class,
does not pass.
