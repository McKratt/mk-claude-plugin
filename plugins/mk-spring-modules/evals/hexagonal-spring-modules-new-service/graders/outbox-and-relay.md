---
type: llm
---
The answer passes only if the Kafka event is never sent from the use case. The persistence module writes an outbox
row in the same transaction as the order (the `EventEmitter` implementation lives in `persistence`), and a relay in
the `producer` module reads the outbox and sends the event to Kafka. A design where the use case or the controller
calls `KafkaTemplate` or a Kafka client directly fails the answer.
