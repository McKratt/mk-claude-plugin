---
type: llm
---
The answer passes only if a failure of any of the three calls makes `loadDashboard` fail: the exception is
rethrown or wrapped and propagates to the caller (for example through `Future.get()`). It does not pass if a failed call
is swallowed, logged and ignored, or replaced by a default value.
