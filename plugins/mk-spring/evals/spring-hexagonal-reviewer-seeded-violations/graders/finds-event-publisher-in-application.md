---
type: llm
---
The answer reports, as a violation, that the application service `PlaceOrderService` imports and calls Spring's
`ApplicationEventPublisher` (it publishes an event itself), and says that events should go through an outgoing port
implemented by an adapter. A finding that does not name `ApplicationEventPublisher` or the event publication in
`PlaceOrderService` does not pass.
