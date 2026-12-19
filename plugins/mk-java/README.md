# mk-java

Java rules shared by the other McKratt plugins: how to write plain Java 25, how to test Java code whatever the
framework, and two read-only reviewers that check a codebase against those rules. It has no dependency, and
[`mk-spring`](../mk-spring/README.md) and [`mk-helidon`](../mk-helidon/README.md) depend on it.

| Type | Name | Invocation | Purpose |
| ---- | ---- | ---------- | ------- |
| Skill | `java25` | `/mk-java:java25` | Plain Java 25 code |
| Skill | `java-testing` | `/mk-java:java-testing` | Java tests, whatever the framework |
| Agent | `java25-reviewer` | `mk-java:java25-reviewer` | Read-only review of Java 25 language usage |
| Agent | `java-testing-reviewer` | `mk-java:java-testing-reviewer` | Read-only review of Java tests |

## Install

In a Claude Code session:

```
/plugin marketplace add McKratt/mk-claude-plugin
/plugin install mk-java@mckratt-plugins
```

Installing `mk-spring` or `mk-helidon` installs `mk-java` with it. To try it from a clone of the repository:
`claude --plugin-dir plugins/mk-java`.

## Skills

Skills fire on their own when the task matches their description; you can also call them by name.

### `java25`

Language and library rules for plain Java 25: domain classes, utilities and standalone code. Framework wiring is out
of scope (it lives in the other plugins), and so are tests (`java-testing`).

- **Final features only.** Preview and incubator features (`--enable-preview`, `jdk.incubator.*`) are forbidden unless
  you ask for one. In Java 25 this rules out structured concurrency (`StructuredTaskScope`) and primitive types in
  patterns.
- **Data and hierarchies**: records for data carriers, sealed types with exhaustive `switch` for closed hierarchies.
- **Pattern matching**: `instanceof` patterns, switch with patterns, record patterns, unnamed patterns and variables.
- **Other final features**: switch expressions, text blocks, flexible constructor bodies, module imports, compact source
  files, `var`, immutable and sequenced collections, streams and gatherers.
- **Concurrency**: virtual threads (virtual-thread executor for I/O-bound work) and scoped values instead of
  `ThreadLocal`.
- **Nullability**: JSpecify (`@NullMarked` on the model and the ports, `@Nullable`), `Optional` for an absent return
  value, never the `javax`, `jakarta`, Spring or Lombok annotations.

### `java-testing`

Framework-independent rules for Java tests. The framework mechanics are in `spring-testing` ([`mk-spring`](../mk-spring/README.md))
and in the testing section of `hexagonal-helidon` ([`mk-helidon`](../mk-helidon/README.md)).

- **Use case tests first** (`*IT`): the application starts on a random port and the test enters through its real entry
  point. Unit tests (`*Test`) come next, for logic that needs no framework. Architecture tests (ArchUnit) run in the
  unit phase. Framework slice tests are the exception, kept for what a use case test cannot reach.
- **Real database** in a container (Testcontainers), never H2 or another embedded substitute; third parties stubbed with
  WireMock on a random port.
- **Maven**: `maven-surefire-plugin` runs `*Test` in the `test` phase, `maven-failsafe-plugin` runs `*IT` in the
  `integration-test` phase.
- **Style**: Arrange / Act / Assert, AssertJ only, BDD Mockito (`given` / `then`) for unit tests, `snake_case` method names
  `should_<expected_behavior>_when_<condition>`, no shared mutable state.

It is based on the `java-testing` skill of McKratt/claude-skills, with one deliberate change: tests that cover a whole
use case come before unit tests.

## Agents

Both agents are read-only (`Read`, `Glob`, `Grep`): they report findings and never modify a file. Ask for them by name,
or let Claude launch them after you wrote Java 25 code or tests. Each finding cites the name of the check that failed.

| Agent | Checks |
| ----- | ------ |
| `java25-reviewer` | Records for data carriers, sealed hierarchies and `switch`, pattern matching, virtual threads, preview features, scoped values vs `ThreadLocal`, flexible constructor bodies, JSpecify (`@NullMarked`, no other annotation), `Optional` instead of `null`, immutable collections. Test code, architecture and framework wiring are out of scope |
| `java-testing-reviewer` | Which test for what, use case tests, database, third parties, `*IT` and failsafe, WireMock without a framework, AssertJ, BDD Mockito, class setup, naming, Arrange / Act / Assert, shared state. Production code is read only to understand what a test covers. Spring tests are reviewed by `spring-testing-reviewer` (`mk-spring`) |

Example prompts: *"Review the Java 25 usage in `src/main/java`"*, *"Review the tests of this module with
java-testing-reviewer"*.

## Layout

```
.claude-plugin/plugin.json      # manifest (name, version)
skills/java25/SKILL.md
skills/java-testing/SKILL.md
agents/java25-reviewer.md
agents/java-testing-reviewer.md
evals/                          # eval cases run by `claude plugin eval`
```
