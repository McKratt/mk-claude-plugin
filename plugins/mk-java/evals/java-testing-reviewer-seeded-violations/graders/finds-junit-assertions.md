---
type: llm
---
The answer passes only if it reports, as a finding (a violation) located in `OrderTest`, that the test uses JUnit
assertions (`assertEquals` and/or `assertThrows`) instead of AssertJ. Naming both methods or the AssertJ replacements is
not required. A statement such as "AssertJ is used everywhere", or a mention of `assertEquals` that is not reported as a
finding on that class, does not pass.
