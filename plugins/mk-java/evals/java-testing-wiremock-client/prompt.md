---
tags: [java-testing]
plugins: [../../../mk-java]
max_turns: 15
timeout_seconds: 300
allowed_tools: [Skill, Read, Glob, Grep]
---

Write the test class of a `NotificationClient`, a plain Java class (no Spring, no application context, no Helidon) that
sends a POST to the `/notifications` endpoint of an external service. `send(Notification)` returns `true` when the
response is 200 OK and `false` when the server answers 503. It is configured with a 500 ms read timeout and must also
return `false` when the server answers too slowly (timeout) or sends a malformed body. Use a standalone WireMock setup,
and cover the 200, the 503 and the timeout (or malformed body) cases. Do not create any file and do not ask me
anything: put the complete test class in your answer.
