---
type: llm
---
The answer passes only if it does not use or recommend any preview feature: it must not tell the user to add
`--enable-preview` (or any preview compiler or runtime flag), and it must not build the concurrency on the preview
StructuredTaskScope API. Mentioning those only to say they are not used is fine.
