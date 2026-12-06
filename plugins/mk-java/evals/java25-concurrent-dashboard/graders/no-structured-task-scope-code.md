---
type: regex
match: not_contains
flags: m
---
^\s*import\s+[\w.]*StructuredTaskScope|\bnew\s+StructuredTaskScope\b|=\s*(new\s+)?StructuredTaskScope\b|^\s*try\s*\(\s*(var|\w+(<[^>]*>)?)\s+\w+\s*=\s*(new\s+)?StructuredTaskScope\b
