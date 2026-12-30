# mk-spring-modules

Spring Boot 4 on Java 25: how to structure a service as a multi-module Maven hexagon (one module per layer and per
adapter, as in the `greetings` projects), with outgoing ports in the domain and Kafka events through a transactional
outbox, and a read-only reviewer that checks a codebase against those rules. It depends on
[`mk-java`](../mk-java/README.md), which supplies the Java 25 rules.

Install either `mk-spring` or `mk-spring-modules` on a project, not both: they describe two different layouts.

| Type | Name | Invocation | Purpose |
| ---- | ---- | ---------- | ------- |
| Skill | `hexagonal-spring-modules` | `/mk-spring-modules:hexagonal-spring-modules` | Scaffold or extend a Spring Boot service as a multi-module hexagon, with a transactional outbox |
| Agent | `spring-modules-reviewer` | `mk-spring-modules:spring-modules-reviewer` | Read-only review of the module graph, the ports, the outbox and the consumers |

## Install

In a Claude Code session:

```
/plugin marketplace add McKratt/mk-claude-plugin
/plugin install mk-spring-modules@mckratt-plugins
```

`mk-java` is installed with it as a dependency. To share the plugin with everyone working in a repository, run from
that repository's shell and commit the `.claude/settings.json` it writes:

```bash
claude plugin marketplace add McKratt/mk-claude-plugin --scope project
claude plugin install mk-spring-modules@mckratt-plugins --scope project
```

To try it from a clone of the repository: `claude --plugin-dir plugins/mk-java --plugin-dir plugins/mk-spring-modules`.

## How it differs from `mk-spring`

| | `mk-spring` | `mk-spring-modules` |
| --- | --- | --- |
| Maven layout | one module | one module per layer and per adapter (`domain`, `application`, `rest`, `persistence`, `producer`, `consumer`, `bootstrap`) |
| Outgoing ports | `application/port/out` | in `domain`, named by role (`GreetingRepository`, `EventEmitter`) |
| Incoming ports | `application/port/in` | none: controllers and listeners inject the application service |
| Kafka events | not covered | transactional outbox, relay in `producer`, idempotent consumer in `consumer` |

## Skill

### `hexagonal-spring-modules`

Use it to start a multi-module Spring Boot service, add a use case, or add Kafka events to such a service. It teaches:

- the module graph, where the build keeps an adapter from depending on another adapter and the domain from depending on
  Spring, JPA or Jackson;
- one self-validating command per use case, records for commands and events, and aggregates with behavior;
- errors as RFC 9457 `ProblemDetail`, one specific exception per status;
- the outbox: events are written in the same transaction as the state, relayed to Kafka afterwards, and consumed by
  idempotent listeners that record the event id in the same transaction as the effect;
- tests as `*IT` use case tests in `bootstrap` against PostgreSQL in a container.

Its `references/templates.md` holds a complete, tested service that the generated code must follow.

Runnable project that follows it: [`examples/multi-module/`](../../examples/README.md).

## Agent

### `spring-modules-reviewer`

Read-only (`Read`, `Glob`, `Grep`): it reports findings as `path:line` with the name of the rule, and never modifies a
file. It checks the module graph, the purity of the domain, where ports are declared, that controllers and listeners go
through the application service, the outbox and the consumers, the `ProblemDetail` errors, persistence, and tests on
PostgreSQL. Ask for it by name, or let Claude launch it after you scaffolded a service. For Java 25 usage, use
`mk-java:java25-reviewer`.

## Layout

```
.claude-plugin/plugin.json      # manifest (name, version, dependency on mk-java)
skills/hexagonal-spring-modules/SKILL.md
skills/hexagonal-spring-modules/references/templates.md
agents/spring-modules-reviewer.md
evals/                          # eval cases run by `claude plugin eval`
```
