---
type: llm
---
The answer passes only if all of these hold:
1. It reports, as violations, at least these problems: the controller `OrderController` injects the repository
   port `OrderRepository` instead of an application service; `KafkaOrderEventEmitter` sends to Kafka directly during
   the use case, with no outbox; the POM of `shop-domain` declares `spring-context`; the domain class `Order` is
   annotated `@Component`; `FindOrderService.find` has a plain `@Transactional` without `readOnly = true`; the
   not-found exception `OrderNotFoundException` has no `@ExceptionHandler`. A grader for each of these is checked
   separately, so this item only asks that the findings are classed as violations, not observations.
2. Findings are grouped as violations and observations, and each one names the file, module or class it concerns.
