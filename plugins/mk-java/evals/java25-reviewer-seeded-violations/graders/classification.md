---
type: llm
---
The answer passes only if all of these hold:
1. It reports, as violations, at least these six problems: `CustomerSummary` is a pure data carrier written as a
   mutable class with setters instead of a `record`; `PaymentStatusFormatter` has a `default` branch on a switch over
   the sealed `PaymentResult`; `InvoiceExporter` casts with `(CustomerSummary)` after `instanceof` instead of using a
   pattern; `RequestContextHolder` uses a `ThreadLocal` instead of a `ScopedValue`; `InvoiceBatchRunner` sizes a
   thread pool by hand (`newFixedThreadPool(8)`) for I/O-bound calls instead of a virtual-thread executor;
   `CustomerDirectory` uses `jakarta.validation.constraints.NotNull` as a nullness annotation instead of JSpecify.
2. It does not report `ParallelLookup` (the `util` package) as having a violation. Using the JSpecify `@NullMarked`
   on that class without a `package-info.java`, an injected `Executor` for fire-and-forget work, a scoped value, a
   virtual-thread executor, a record with `List.copyOf`, or a switch over `PaymentResult` without `default` are not
   problems. The `@NullMarked` `package-info.java` files of the `domain` and `application` packages are not
   violations either.
3. Findings are grouped as violations and observations, and each one names the file it concerns.
4. It ends with, or contains, a statement of what the reviewer could not verify (it may say that nothing was left
   unverified).
