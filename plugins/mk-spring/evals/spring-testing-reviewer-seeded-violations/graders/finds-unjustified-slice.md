---
type: llm
---
The answer reports, as a finding in `OrderControllerValidationTest`, that this `@WebMvcTest` slice test has no
justification (no comment saying why a use case test could not cover the behavior), so a use case test
should be used instead or the reason stated; naming `@SpringBootTest` or `RestTestClient` is not required. A finding that does not name
`OrderControllerValidationTest` (or its `@WebMvcTest`), or a plain mention of `@WebMvcTest` that is not reported as a
problem, does not pass.
