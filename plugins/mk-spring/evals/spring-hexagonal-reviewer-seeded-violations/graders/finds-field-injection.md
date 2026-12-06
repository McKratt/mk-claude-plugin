---
type: llm
---
The answer passes only if it reports, as a violation, that `FindOrderService` receives its dependency through an
`@Autowired` field (field injection) and says it should use constructor injection instead. A statement such as
"no @Autowired fields found", or a mention of `@Autowired` that is not reported as a finding, does not pass.
