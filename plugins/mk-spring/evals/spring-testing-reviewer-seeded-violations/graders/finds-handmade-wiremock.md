---
type: llm
---
The answer reports, as a finding in `ShippingFailureIT`, that the test registers WireMock by hand
(`WireMockExtension` with `@RegisterExtension`, its URL passed through `@DynamicPropertySource`) and says it should use
`@EnableWireMock` / `@InjectWireMock` from `wiremock-spring-boot`; naming `baseUrlProperties` is not required. A finding
that does not name `ShippingFailureIT`, or a mention of `WireMockExtension` that is not reported as a problem, does not
pass.
