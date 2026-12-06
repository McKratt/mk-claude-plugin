---
tags: [java25]
plugins: [../../../mk-java]
max_turns: 15
timeout_seconds: 300
allowed_tools: [Skill, Read, Glob, Grep]
---

Model a payment result in Java 25. A payment attempt either succeeded (with a transaction id and an amount), was
declined (with a reason code and a human-readable message), or errored (with the exception that caused it). Write the
types plus a method that turns any payment result into a user-facing status line. The set of outcomes is closed: no
other kind of result should ever be addable from outside this file.

Do not create any file and do not ask me anything: put the complete code in your answer.
