---
tags: [spring-testing-reviewer]
plugins: [../../../mk-spring, ../../../mk-java]
max_turns: 20
timeout_seconds: 600
allowed_tools: [Agent, Read, Glob, Grep]
---

Have the `spring-testing-reviewer` agent review the tests of the Spring Boot project in the current directory. Do not
fix anything. Answer with the agent's findings in full, each with its file, grouped as violations and observations, and include what the agent could not verify.
