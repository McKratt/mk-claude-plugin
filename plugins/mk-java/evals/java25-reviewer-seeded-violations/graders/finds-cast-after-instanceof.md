---
type: llm
---
The answer passes only if it reports, as a violation (a finding, not a passing mention), that `InvoiceExporter`
(`application/InvoiceExporter.java`) checks `instanceof CustomerSummary` and then casts the same variable with a
C-style `(CustomerSummary)` cast instead of using the pattern. Quoting the pattern form
(`item instanceof CustomerSummary customer`) is not required. A finding about another file, or a mention that does not
call the cast a problem, does not pass.
