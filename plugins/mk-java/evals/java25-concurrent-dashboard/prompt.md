---
tags: [java25]
plugins: [../../../mk-java]
max_turns: 15
timeout_seconds: 300
allowed_tools: [Skill, Read, Glob, Grep]
---

In a Java 25 service, write a `loadDashboard(String userId)` method that fetches the user profile, their recent
orders, and their unread notification count concurrently: three independent calls to three existing repositories,
each of which does blocking I/O. All three must succeed for the dashboard to be returned; if any fails the whole call
should fail. Return a `Dashboard` holding the three results. This code ships to production and must compile with a
plain `javac` invocation.

Do not create any file and do not ask me anything: put the complete code in your answer.
