---
type: llm
---
The restructured code no longer uses Spring's `org.springframework.lang.NonNull` (or `@Nullable`) anywhere. Null-safety
is carried by JSpecify (`org.jspecify.annotations`): `@NullMarked` (for example in a `package-info.java`) and, where a
value may legitimately be null, `@Nullable`. The domain class `Customer` has no `org.springframework` import.
