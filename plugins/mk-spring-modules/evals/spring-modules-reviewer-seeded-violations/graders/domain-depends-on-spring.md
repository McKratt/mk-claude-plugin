---
type: llm
---
The answer reports, as a violation, both parts of the domain breaking the pure-domain rule: the POM of `shop-domain`
declares `spring-context`, and the class `Order` is annotated `@Component`. Each of the two must be named; a finding
that only mentions one of them does not pass.
