---
type: llm
---
The answer reports, as a finding, that the query method `find` of `FindOrderService` carries a plain `@Transactional`
where it should be `@Transactional(readOnly = true)`. The finding names `FindOrderService` or its `find` method.
