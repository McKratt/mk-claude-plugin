---
type: llm
---
The answer reports, as a finding in `ShippingFailureIT`, that the test uses `@AutoConfigureWireMock` (Spring Cloud
Contract) and says it should use `@EnableWireMock` / `@InjectWireMock` from `wiremock-spring-boot`; naming `baseUrlProperties`
is not required. A finding that does not name `ShippingFailureIT`, or a mention of `@AutoConfigureWireMock` that is
not reported as a problem, does not pass.
