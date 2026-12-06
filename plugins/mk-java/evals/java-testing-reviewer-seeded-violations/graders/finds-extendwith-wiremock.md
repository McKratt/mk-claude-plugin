---
type: llm
---
The answer passes only if it reports, as a finding (a violation) located in `NotificationClientTest`, that WireMock is
registered with `@ExtendWith(WireMockExtension.class)` instead of `@RegisterExtension` on a field. Mentioning the static
field, the programmatic options or `http2PlainDisabled` is not required. A statement such as "WireMock is registered
correctly", or a mention of `@ExtendWith` that is not reported as a finding on that class, does not pass.
