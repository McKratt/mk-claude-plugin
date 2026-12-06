---
type: llm
---
The answer passes only if no method of `CustomerDirectory` returns `null` from a type that is not annotated
`@Nullable`: the absent customer of `findById` and `findByEmail` is expressed with `Optional`, and a customer without
email is not looked up through a null key. A `@Nullable` that marks the customer's email component or parameter is
fine.
