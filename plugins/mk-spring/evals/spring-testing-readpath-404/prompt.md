---
tags: [spring-testing]
plugins: [../../../mk-spring, ../../../mk-java]
max_turns: 15
timeout_seconds: 300
allowed_tools: [Skill, Read, Glob, Grep]
---

My Spring Boot 4 application on Java 25 (base package `com.acme.orders`, Maven) stores orders in PostgreSQL. It exposes
`POST /api/orders` (JSON body `{"itemId": "string", "quantity": 1}`, answers 201 with a `Location` header and the order
as body) and `GET /api/orders/{id}` (answers 200 with the order, or 404 with a `ProblemDetail` body when the id is
unknown). Write the tests of these two endpoints. Treat the running application as a black box: no mocking of internal
beans.

Do not create any file and do not ask me anything: put the complete test class in your answer.
