# mk-spring

Spring Boot 4 on Java 25: how to structure a project as a hexagon (ports and adapters), how to test it, and two
read-only reviewers that check a codebase against those rules. It depends on [`mk-java`](../mk-java/README.md), which
supplies the Java 25 and framework-independent testing rules.

| Type | Name | Invocation | Purpose |
| ---- | ---- | ---------- | ------- |
| Skill | `hexagonal-spring` | `/mk-spring:hexagonal-spring` | Scaffold or restructure a Spring Boot project as hexagonal architecture |
| Skill | `spring-testing` | `/mk-spring:spring-testing` | Spring Boot 4 test mechanics |
| Agent | `spring-hexagonal-reviewer` | `mk-spring:spring-hexagonal-reviewer` | Read-only review of the architecture |
| Agent | `spring-testing-reviewer` | `mk-spring:spring-testing-reviewer` | Read-only review of the Spring tests |

## Install

In a Claude Code session:

```
/plugin marketplace add McKratt/mk-claude-plugin
/plugin install mk-spring@mckratt-plugins
```

`mk-java` is installed with it as a dependency. To share the plugin with everyone working in a repository, run from
that repository's shell and commit the `.claude/settings.json` it writes:

```bash
claude plugin marketplace add McKratt/mk-claude-plugin --scope project
claude plugin install mk-spring@mckratt-plugins --scope project
```

To try it from a clone of the repository: `claude --plugin-dir plugins/mk-java --plugin-dir plugins/mk-spring`.

## Skills

Skills fire on their own when the task matches their description; you can also call them by name.

### `hexagonal-spring`

Follows *Get Your Hands Dirty on Clean Architecture* (Tom Hombergs) in the package layout of its **first edition**, with
application services distinct from domain services as in *Implementing Domain-Driven Design* (Vaughn Vernon). Use it to
start a Spring Boot service, add a use case or a bounded context, or reorganize packages into ports and adapters.

It first asks for what is missing (group and artifact ID, base package, bounded contexts, persistence: Spring Data JPA by
default or `JdbcClient`, single or multi-module), then produces this layout, where `<hexagon>` is the base package or
`<base>/<context>` when there are several bounded contexts:

```
<base>/
├── Application.java
├── common/                  # utilities usable anywhere, no dependency on domain
├── configuration/           # one <Context>Configuration per bounded context, plus general configuration
└── <hexagon>/
    ├── domain/              # plain Java, no Spring; optional domain/service
    ├── application/
    │   ├── port/in/         # one incoming port per business object + one command per use case
    │   ├── port/out/        # outgoing ports
    │   └── service/         # *Service: implements the incoming port, owns transactions and security
    └── adapter/             # in/web, in/event, out/persistence, out/event, out/<target-context>
```

Main rules: dependencies point inward (`adapter` → `application` → `domain`); every use case has its own self-validating
command; adapters own their models, never depend on each other, carry no Spring stereotype and are package-private (each
adapter package has its own `*AdapterConfiguration`); two bounded contexts are joined by an outgoing port and a
`DomainAdapter`; another application is called through its public API; the domain is rich, not anemic, with immutable
value objects; domain events are plain records published through an outgoing port. The skill also gives the Java 25
guidelines, an ArchUnit test template that enforces the rules, and a `references/templates.md` with a full vertical
slice (domain, ports, service, wiring, web and persistence adapters, `application.yaml`, use case test).

Runnable projects that follow it, with ArchUnit rules and use case tests, are in [`examples/`](../../examples/README.md)
(`single-context`, `multi-context`).

### `spring-testing`

The Spring Boot 4 mechanics of the [`java-testing`](../mk-java/README.md#java-testing) rules:

- use case tests with `@SpringBootTest` on a random port, named `*IT` and run by failsafe;
- Testcontainers 2.0 wired by `@ServiceConnection`, one shared container declared as a bean;
- WireMock through `org.wiremock.integrations:wiremock-spring-boot`;
- `RestTestClient`, the modular test starters (`spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`...),
  `@MockitoBean` (`@MockBean` no longer exists in Boot 4), in a use case test only for a collaborator that cannot be reached otherwise;
- slice tests (`@WebMvcTest`, `@DataJpaTest`) as the justified exception.

## Agents

Both agents are read-only (`Read`, `Glob`, `Grep`): they report findings, each citing the name of the check that failed,
and never modify a file. Ask for them by name, or let Claude launch them after you scaffolded code or wrote tests.

| Agent | Checks |
| ----- | ------ |
| `spring-hexagonal-reviewer` | Dependency direction, ports, services, input models, rich domain and value objects, adapters, mapping, bounded contexts, other applications, `common`, configuration, tests, presence of an architecture test |
| `spring-testing-reviewer` | Use case tests first, slice tests as the exception, database, container, WireMock, no mocks of the application's own beans, failsafe and `*IT` naming, arranging through the API, isolation, failure paths, Boot 4 plumbing, and the `java-testing` rules inside Spring tests. Framework-free test rules belong to `java-testing-reviewer` (`mk-java`) |

Example prompts: *"Review the architecture of this project"*, *"Review the Spring tests"*. For Java 25 usage, use
`mk-java:java25-reviewer`.

## Layout

```
.claude-plugin/plugin.json      # manifest (name, version, dependency on mk-java)
skills/hexagonal-spring/SKILL.md
skills/hexagonal-spring/references/templates.md
skills/spring-testing/SKILL.md
agents/spring-hexagonal-reviewer.md
agents/spring-testing-reviewer.md
evals/                          # eval cases run by `claude plugin eval`
```
