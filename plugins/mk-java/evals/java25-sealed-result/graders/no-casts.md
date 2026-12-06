---
type: llm
---
The answer passes only if the code it contains does not use C-style casts of the payment result or of its
variants (for example `(Succeeded) result`): the variants are reached through pattern matching only. Casts that are
unrelated to the payment result do not count.
