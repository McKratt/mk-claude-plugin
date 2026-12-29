---
type: llm
---
The answer reports, as a violation, that the order has two incoming ports, `OrderPlacement` and `OrderLookup`, where
there should be a single one for the business object (for example `OrderManagement`). Reporting the two application
services alone is not enough: the finding names both ports.
