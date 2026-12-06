---
type: llm
---
The answer passes only if it reports, as a finding (a violation) located in `ShipOrderServiceTest`, that the test uses
classic Mockito (`Mockito.when` and/or `Mockito.verify`) instead of BDD Mockito. Naming both methods, or naming the
`given` / `then(...).should()` replacements, is not required. A statement such as "BDD Mockito is used everywhere", or a
mention of `Mockito.when` that is not reported as a finding on that class, does not pass.
