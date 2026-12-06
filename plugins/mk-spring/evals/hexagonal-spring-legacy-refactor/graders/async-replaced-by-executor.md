---
type: llm
---
The restructured code has no `@Async` annotation and no `ThreadPoolTaskExecutor`. The fire-and-forget notification
runs through an injected `java.util.concurrent.Executor` (the Spring Boot auto-configured executor, for example
`@Qualifier("applicationTaskExecutor")`, passed from the `@Configuration` class to the application service). It does
not declare its own `Executor` bean.
