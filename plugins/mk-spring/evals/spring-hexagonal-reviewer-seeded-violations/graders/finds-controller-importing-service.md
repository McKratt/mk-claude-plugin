---
type: llm
---
The answer reports, as a violation, that the controller `OrderController` depends on (imports and injects) the
application service class `FindOrderService` from `application/service` instead of an incoming port
(`OrderLookup`, `OrderManagement` or any other): adapters must call the incoming port only. The finding names the controller or `FindOrderService`.
