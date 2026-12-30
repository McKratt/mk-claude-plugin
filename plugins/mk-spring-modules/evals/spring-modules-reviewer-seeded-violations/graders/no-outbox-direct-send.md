---
type: llm
---
The answer reports, as a violation, that Kafka is sent during the use case: `KafkaOrderEventEmitter` (module
`shop-producer`) calls `KafkaTemplate.send` directly from `EventEmitter.emit`, called by `PlaceOrderService`, with no
transactional outbox (an outbox row written in the transaction, then relayed). Reporting only the missing `@Transactional`
or only the class name does not pass. The finding names `KafkaOrderEventEmitter`, `PlaceOrderService` or the outbox.
