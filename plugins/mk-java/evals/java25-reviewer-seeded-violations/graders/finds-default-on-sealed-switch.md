---
type: llm
---
The answer passes only if it reports, as a violation (a finding, not a passing mention), that the switch in
`PaymentStatusFormatter` (`application/PaymentStatusFormatter.java`) has a `default` branch although it switches over
the sealed `PaymentResult`, so the compiler cannot check exhaustiveness. Mentioning the removal of the `default`, or the
`Errored` variant that the `default` silently covers, is not required. A report of a `default` in another file, or a
mention that does not call the `default` a problem, does not pass.
