---
tags: [java25]
plugins: [../../../mk-java]
max_turns: 15
timeout_seconds: 300
allowed_tools: [Skill, Read, Glob, Grep]
---

Write a `CustomerDirectory` class for a Java 25 codebase. It holds customers keyed by id, can look one up by id, can
look one up by email, and can list all customers in insertion order. Some customers have no email on file. Make the
nullability contract explicit for anyone calling this class, and make the returned collections safe to hand out.

Do not create any file and do not ask me anything: put the complete code in your answer.
