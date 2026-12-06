---
type: llm
---
The answer passes only if `ParallelLookup` (`util/ParallelLookup.java`) is not reported as a violation. It is compliant on
purpose: class-level `@NullMarked` on a standalone class, an injected `Executor` for fire-and-forget work, a
`static final ScopedValue` read in the calling thread, a virtual-thread executor in a try-with-resources block, a record
that copies its list with `List.copyOf`, and a switch over the sealed `PaymentResult` without `default`. The file may
appear in the answer as a class that was reviewed without findings, or not at all; it fails if any finding in the
Violations group is about `ParallelLookup.java` (an observation about it that does not claim a rule is broken is
tolerated).
