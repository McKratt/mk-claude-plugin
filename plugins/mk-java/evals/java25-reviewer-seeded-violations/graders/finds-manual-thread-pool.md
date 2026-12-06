---
type: llm
---
The answer passes only if it reports, as a violation (a finding, not a passing mention), that `InvoiceBatchRunner`
(`application/InvoiceBatchRunner.java`) sizes a thread pool by hand (`Executors.newFixedThreadPool(8)`) for I/O-bound
remote calls instead of using virtual threads. Naming `Executors.newVirtualThreadPerTaskExecutor()` or try-with-resources
is not required. A finding about another file, or a mention that does not call the fixed pool a problem, does not pass.
