---
type: llm
---
The answer passes only if `PlaceOrderServiceTest` is not reported as a violation: it uses `@ExtendWith(MockitoExtension.class)`,
BDD Mockito (`then(...).should()`), AssertJ, snake_case `should_..._when_...` names and Arrange / Act structure
(its second test merges Act and Assert because it only checks an exception, which the rules allow). The file may appear
in the answer as a class that was reviewed without findings, or not at all; it fails if any finding in the Violations
group is about `PlaceOrderServiceTest` (an observation about it that does not claim a rule is broken is tolerated).
