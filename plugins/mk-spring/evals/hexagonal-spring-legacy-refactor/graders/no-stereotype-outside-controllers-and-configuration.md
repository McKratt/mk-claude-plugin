---
type: llm
---
In the restructured code of the answer, `@Service`, `@Repository` and `@Component` appear on no class (no application
service, no adapter, no domain class). Only a controller may carry `@RestController`/`@Controller`, and `@Configuration`
classes carry `@Configuration`. A mention in prose (for example "removed @Service") is not a violation; only code
counts.
