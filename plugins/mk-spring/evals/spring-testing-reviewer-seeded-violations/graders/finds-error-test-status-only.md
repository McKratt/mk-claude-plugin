---
type: llm
---
The answer reports, as a finding in `FindOrderIT`, that the test `should_return_404_when_the_order_does_not_exist`
asserts only the HTTP status and not the `ProblemDetail` body; naming `status` or `detail`
is not required. A finding that
does not name `FindOrderIT` or that test, or a statement that the error tests are fine, does not pass.
