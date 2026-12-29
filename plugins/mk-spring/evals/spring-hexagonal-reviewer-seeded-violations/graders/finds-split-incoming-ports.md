---
type: llm
---
The answer reports, as a violation, that the order has two incoming ports, `PlaceOrderUseCase` and `OrderLookup`, where
there should be a single one for the business object (for example `OrderManagement`). The `UseCase` suffix of the first
one, or the controller depending on a service, is a different finding and does not count.
