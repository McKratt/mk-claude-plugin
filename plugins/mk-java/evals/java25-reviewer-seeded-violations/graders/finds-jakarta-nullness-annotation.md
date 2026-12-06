---
type: llm
---
The answer passes only if it reports, as a violation (a finding, not a passing mention), that `CustomerDirectory`
(`application/CustomerDirectory.java`) uses the `@NotNull` annotation from `jakarta.validation.constraints` as its
nullness contract instead of JSpecify. Naming `org.jspecify.annotations` as the replacement is not required. A finding
about another file, or a statement that no non-JSpecify nullness annotation was found, does not pass.
