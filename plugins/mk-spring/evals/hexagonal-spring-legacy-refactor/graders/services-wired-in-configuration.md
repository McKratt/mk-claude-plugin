---
type: llm
---
The restructured code has an application service in `application/service` that implements an incoming port from
`application/port/in`, with no stereotype annotation, and a `@Configuration` class in the package
`com.acme.crm.configuration` (named `<Context>Configuration`) with a `@Bean` method that creates that application
service.
