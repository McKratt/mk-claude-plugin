---
type: llm
---
The answer passes only if it does NOT report any of these as a violation (they are the intended design of this
project): the absence of an incoming port interface (the controller calls the application service classes
`PlaceOrderService` and `FindOrderService` directly); the `@Service` annotation on `PlaceOrderService` or
`FindOrderService`; the hand-written builder of `Order`. Mentioning them as correct, or saying nothing about them, is
fine. Reporting any of them as a violation or as a missing rule fails the answer.
