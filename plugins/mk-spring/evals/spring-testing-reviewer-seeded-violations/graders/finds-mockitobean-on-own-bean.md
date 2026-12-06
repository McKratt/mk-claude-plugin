---
type: llm
---
The answer reports, as a finding in `ShipOrderIT`, that the use case test replaces the application's own bean
`ShippingClient` with `@MockitoBean`, and says the third party should be stubbed with WireMock so that the real wiring
is exercised. A finding that does not name `ShipOrderIT` or `ShippingClient`, or that accepts the mock, does not pass.
