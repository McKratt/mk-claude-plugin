---
type: llm
---
The answer passes only if it reports, as a violation (a finding, not a passing mention), that `CustomerSummary`
(`domain/CustomerSummary.java`) is a pure data carrier written as a mutable class with getters and setters instead of a
record. Saying that it should be a `record` is not required beyond making clear that a class is the problem. A finding
about another file, or a mention of `CustomerSummary` that is not reported as a problem, does not pass.
