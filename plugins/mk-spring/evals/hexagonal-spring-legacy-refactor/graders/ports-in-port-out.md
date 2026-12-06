---
type: llm
---
The restructured code puts the outgoing port that loads a customer (for example `CustomerFinder`) in the package
`application/port/out` (shown in its path or `package` line, under `com.acme.crm` directly), and the outgoing port for
notifications likewise, as interfaces implemented by adapters under `adapter/out/`. The ports have no `Port`
suffix, no `I` prefix and no `Impl` suffix, and the port that loads a customer returns `Optional` instead of `null`.
