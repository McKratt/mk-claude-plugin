---
tags: [hexagonal-spring-modules]
plugins: [../../../mk-spring-modules, ../../../mk-java]
max_turns: 15
timeout_seconds: 300
allowed_tools: [Skill, Read, Glob, Grep]
---

New Spring Boot 4 service on Java 25: group `com.acme`, base package `com.acme.shop`, REST API and PostgreSQL
persistence. Its first use case is placing an order, and when an order is placed the service publishes an event to
Kafka. The ports are declared in the domain.

Do not create any file and do not ask me anything. Answer with two parts: the Maven modules of the project, then the
Java files of this vertical slice with their full paths under the module's `src/main/java/`, one line each saying what
the file is.
