---
type: llm
---
The answer passes only if it reports, as a violation (a finding, not a passing mention), that `RequestContextHolder`
(`application/RequestContextHolder.java`) uses a `ThreadLocal`. Naming `ScopedValue` as the replacement is not
required. A finding about another file, a mention of `ThreadLocal` in the rules only, or a statement that no
`ThreadLocal` was found, does not pass.
