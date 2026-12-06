---
type: llm
---
The answer reports, as a finding in `OrderRepositoryTest` (or the H2 test dependency it relies on), that the
`@DataJpaTest` runs against an embedded database (H2) instead of the real database engine in a
Testcontainers container; naming `Replace.ANY` or `Replace.NONE` is not
required. A finding that only says the slice
lacks a justification, or a mention of H2 that is not reported as a problem, does not pass.
