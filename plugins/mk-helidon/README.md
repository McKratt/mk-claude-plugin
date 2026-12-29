# mk-helidon

Helidon 27 (formerly Helidon SE) on Java 27: how to structure a project as a hexagon (ports and adapters) wired by hand, without a
dependency injection container, and a read-only reviewer that checks a codebase against those rules. It depends on
[`mk-java`](../mk-java/README.md), which supplies the Java (25 language level, unchanged in 27) and framework-independent testing rules.

| Type | Name | Invocation | Purpose |
| ---- | ---- | ---------- | ------- |
| Skill | `hexagonal-helidon` | `/mk-helidon:hexagonal-helidon` | Scaffold or restructure a Helidon project as hexagonal architecture |
| Agent | `helidon-hexagonal-reviewer` | `mk-helidon:helidon-hexagonal-reviewer` | Read-only review of the architecture |

## Install

In a Claude Code session:

```
/plugin marketplace add McKratt/mk-claude-plugin
/plugin install mk-helidon@mckratt-plugins
```

`mk-java` is installed with it as a dependency. To share the plugin with everyone working in a repository, run from
that repository's shell and commit the `.claude/settings.json` it writes:

```bash
claude plugin marketplace add McKratt/mk-claude-plugin --scope project
claude plugin install mk-helidon@mckratt-plugins --scope project
```

To try it from a clone of the repository: `claude --plugin-dir plugins/mk-java --plugin-dir plugins/mk-helidon`.

## Skill: `hexagonal-helidon`

The skill fires on its own when you start a Helidon service, add a use case or a bounded context, or reorganize a
Helidon codebase; you can also call it by name. It follows *Get Your Hands Dirty on Clean Architecture* (Tom Hombergs) in
the package layout of its **first edition**, with application services distinct from domain services as in
*Implementing Domain-Driven Design* (Vaughn Vernon).

**It targets Helidon 27, the newest release, on Java 27**, not the LTS line: Helidon now follows the JDK releases, and
4.x stays the LTS until Helidon 29. You need a JDK 27. The skill uses the `io.helidon.applications:helidon-se` parent in
its latest 27.x version and stays on stable APIs (Injection, Declarative and Data are preview in 27, Data JDBC is incubating).
A later major is not used without asking you.

It first asks for what is missing (group and artifact ID, base package, bounded contexts, persistence: plain JDBC on a
HikariCP pool by default, database engine, Flyway), then produces this layout, where `<hexagon>` is the base package or
`<base>/<context>` when there are several bounded contexts:

```
<base>/
├── <App>Application.java
├── common/                  # utilities usable anywhere; with several contexts, common/persistence/DbTransactions
├── configuration/           # <Context>Configuration per bounded context + <App>Configuration (composition root)
└── <hexagon>/
    ├── domain/              # plain Java; optional domain/service
    ├── application/
    │   ├── port/in/         # one incoming port per business object + one command per use case
    │   ├── port/out/        # outgoing ports, including TransactionRunner
    │   └── service/         # *Service: implements the incoming port, owns transactions
    └── adapter/             # in/web (Helidon HttpService controllers), out/persistence (JDBC + Hikari), out/<target-context>
```

Main rules: dependencies point inward (`adapter` → `application` → `domain`); every use case has its own self-validating
command; adapters own their models and never depend on each other; **there is no container**: the `configuration`
classes are the composition root and create the objects with `new`; each adapter package exposes one public
`*AdapterConfiguration`; configuration is Helidon Config in `application.yaml`; persistence is plain JDBC on a Hikari
pool (no Helidon DbClient); two bounded contexts are joined by an outgoing port and a `DomainAdapter`; the domain is
rich, not anemic. The skill also covers the Java 27 guidelines and testing (use case tests `*IT` run by failsafe), and
`references/templates.md` holds a full vertical slice.

Runnable projects that follow it, with ArchUnit rules and use case tests, are in [`examples/`](../../examples/README.md)
(`helidon-single-context`, `helidon-multi-context`).

## Agent: `helidon-hexagonal-reviewer`

Read-only (`Read`, `Glob`, `Grep`): it reports findings, each citing the name of the check that failed, and never
modifies a file. Ask for it by name, or let Claude launch it after you scaffolded a service.

It checks: Helidon and Java versions (27), dependency direction, ports, services and transactions, input models, rich domain
and value objects, adapters (`HttpService` controllers), mapping, bounded contexts, other applications, `common`,
configuration and wiring without a container, tests, presence of an architecture test.

Example prompt: *"Review the architecture of this Helidon service"*. For Java 25 usage or tests, use
`mk-java:java25-reviewer` and `mk-java:java-testing-reviewer`.

## Layout

```
.claude-plugin/plugin.json      # manifest (name, version, dependency on mk-java)
skills/hexagonal-helidon/SKILL.md
skills/hexagonal-helidon/references/templates.md
agents/helidon-hexagonal-reviewer.md
evals/                          # eval cases run by `claude plugin eval`
```
