# mk-claude-plugin

A Claude Code marketplace (`mckratt-plugins`) with four plugins for Java projects and one for PlantUML diagrams. Each plugin has a `README.md` at its root that describes it in detail and explains how to install and use it ([`mk-java`](plugins/mk-java/README.md), [`mk-spring`](plugins/mk-spring/README.md), [`mk-spring-modules`](plugins/mk-spring-modules/README.md), [`mk-helidon`](plugins/mk-helidon/README.md), [`mk-plantuml`](plugins/mk-plantuml/README.md)):

| Plugin | Depends on | Contents |
| ------ | ---------- | -------- |
| `mk-java` | | Java skills and agents shared by the other plugins |
| `mk-spring` | `mk-java` | Spring Boot skills and agents |
| `mk-spring-modules` | `mk-java` | Spring Boot skill and agent for a multi-module hexagon (one Maven module per layer and adapter, Kafka outbox) |
| `mk-helidon` | `mk-java` | Helidon 27 skills and agent |
| `mk-plantuml` | | The `plantroute` CLI (source and launcher), a skill that runs it, and an agent that verifies the SVG files generated from PlantUML diagrams |

## Contents

| Plugin | Type | Name | Invocation | Purpose |
| ------ | ---- | ---- | ---------- | ------- |
| `mk-java` | Skill | `java25` | `/mk-java:java25` | Plain Java 25 code: records, sealed types, pattern matching, gatherers, virtual threads, scoped values, JSpecify nullability; final features only, never preview |
| `mk-java` | Skill | `java-testing` | `/mk-java:java-testing` | Java tests, whatever the framework: use case tests first (Testcontainers, WireMock, failsafe), unit tests (AssertJ, BDD Mockito), slice tests as the exception |
| `mk-java` | Agent | `java25-reviewer` | `mk-java:java25-reviewer` | Read-only review of Java 25 language usage (records, sealed switches, virtual threads, scoped values, JSpecify) against the `java25` rules |
| `mk-java` | Agent | `java-testing-reviewer` | `mk-java:java-testing-reviewer` | Read-only review of Java tests, whatever the framework, against the `java-testing` rules |
| `mk-spring` | Skill | `hexagonal-spring` | `/mk-spring:hexagonal-spring` | Structure a Spring Boot / Java 25 project following *Get Your Hands Dirty on Clean Architecture* (first-edition layout) and Vernon's application vs. domain services |
| `mk-spring` | Skill | `spring-testing` | `/mk-spring:spring-testing` | Spring Boot 4 test mechanics: `@SpringBootTest` use case tests, `@ServiceConnection`, `wiremock-spring-boot`, `RestTestClient`, slice tests |
| `mk-spring` | Agent | `spring-hexagonal-reviewer` | `mk-spring:spring-hexagonal-reviewer` | Read-only review of a codebase against the `hexagonal-spring` rules |
| `mk-spring` | Agent | `spring-testing-reviewer` | `mk-spring:spring-testing-reviewer` | Read-only review of the tests of a Spring Boot codebase against the `spring-testing` and `java-testing` rules |
| `mk-spring-modules` | Skill | `hexagonal-spring-modules` | `/mk-spring-modules:hexagonal-spring-modules` | Scaffold or extend a Spring Boot 4 service as a multi-module Maven hexagon (one module per layer and adapter), outgoing ports in the domain, Kafka events through a transactional outbox |
| `mk-spring-modules` | Agent | `spring-modules-reviewer` | `mk-spring-modules:spring-modules-reviewer` | Read-only review of a multi-module service against the `hexagonal-spring-modules` rules (module graph, pure domain, ports, outbox, consumers) |
| `mk-helidon` | Skill | `hexagonal-helidon` | `/mk-helidon:hexagonal-helidon` | Structure a Helidon 27 / Java 27 project following the same book, wired by hand without a container |
| `mk-helidon` | Agent | `helidon-hexagonal-reviewer` | `mk-helidon:helidon-hexagonal-reviewer` | Read-only review of a Helidon codebase against the `hexagonal-helidon` rules |
| `mk-plantuml` | Skill | `plantroute` | `/mk-plantuml:plantroute` | Runs the `plantroute` CLI on `.puml` files (PlantUML places the boxes, plantroute recomputes every arrow and writes `NAME.routed.svg`), explains its exit code and options, then has `plantuml-svg-checker` verify the result |
| `mk-plantuml` | Agent | `plantuml-svg-checker` | `mk-plantuml:plantuml-svg-checker` | Read-only verification of an SVG just generated from a PlantUML diagram (`plantuml -tsvg`, [`plantroute`](#plantuml-svg-verification)): error picture, size and viewBox, overlapping boxes, arrows that overlap, cross a box, a package, a title or a label, or cross obliquely, then a look at the rendered picture. Launched by the `plantroute` skill, or by Claude after any SVG generation |

## Install

In a Claude Code session, add the marketplace, then install the plugin of your framework; `mk-java` is installed with
it as a dependency:

```
/plugin marketplace add McKratt/mk-claude-plugin
/plugin install mk-spring@mckratt-plugins
/plugin install mk-spring-modules@mckratt-plugins   # alternative to mk-spring: install one of the two on a project, not both
/plugin install mk-helidon@mckratt-plugins
/plugin install mk-plantuml@mckratt-plugins     # independent of the Java plugins
```

To share it with everyone working in a repository, run from that repository's shell and commit the `.claude/settings.json` they write:

```bash
claude plugin marketplace add McKratt/mk-claude-plugin --scope project
claude plugin install mk-spring@mckratt-plugins --scope project   # or mk-spring-modules, mk-helidon
```

The former single plugin `mk-claude-plugin` no longer exists: uninstall it (`/plugin uninstall mk-claude-plugin@mckratt-plugins`)
and install the new ones.

## PlantUML SVG verification

The `mk-plantuml` plugin runs the `plantroute` CLI (Rust source and a launcher, built on first use), then checks every SVG
generated from a PlantUML diagram with an agent and a Python script. Requirements, install, options, guarantees and
limits are in [its README](plugins/mk-plantuml/README.md).

## Layout

```
.claude-plugin/marketplace.json            # makes this repository a marketplace listing the plugins
plugins/<plugin>/.claude-plugin/plugin.json # manifest of each plugin (name, version, dependencies)
plugins/<plugin>/README.md                 # what the plugin contains, how to install and use it (English; update it with the plugin)
plugins/<plugin>/skills/<name>/SKILL.md    # one directory per skill
plugins/<plugin>/skills/<name>/references/ # supporting files a skill reads on demand (for example templates.md)
plugins/<plugin>/agents/<name>.md          # one file per subagent
plugins/<plugin>/scripts/                  # scripts of a plugin (mk-plantuml: the SVG checker)
plugins/<plugin>/tools/                    # programs a plugin runs by path (mk-plantuml: the plantroute launcher)
plugins/<plugin>/tests/                    # unit tests of a plugin's scripts (mk-plantuml), run with `python3 -m unittest`
plugins/<plugin>/evals/<case>/             # eval cases of its skills and agents (prompt.md + graders/), run by `claude plugin eval`
tests/check_plugin.py                      # static checks: manifests, frontmatter, links, README, eval coverage
tests/check_skill_templates.py             # builds the Java written in the skills (contexts: skill_snippet_contexts.txt)
examples/                                  # runnable Spring Boot and Helidon projects that follow the skills, built by CI
```

## Develop and test locally

```bash
claude plugin validate .                    # the marketplace
claude plugin validate plugins/mk-spring    # one plugin
claude --plugin-dir plugins/mk-java --plugin-dir plugins/mk-spring
```

Run `/reload-plugins` inside a session after editing files.

## Tests

Two levels:

- **Static checks** (free, run by the [`plugin`](.github/workflows/plugin.yml) workflow): `claude plugin validate` on the marketplace and each plugin, and
  `python3 tests/check_plugin.py`. The script fails if a skill or agent has no eval case tagged with its name, if a
  plugin has no case tagged `negative`, or if a case does not load its plugin and the plugin's dependencies. The unit
  tests of `mk-plantuml` (its checker script) run there too.
  The script also keeps the rules that `mk-spring` and `mk-helidon` share identical: a block between
  `<!-- shared: NAME -->` and `<!-- /shared -->` in a `SKILL.md` or an agent must read the same in every file carrying
  `NAME`. Change all copies together, and inside a block cite another rule by its name, not its number.
- **Evals** (real Claude sessions, run locally only, not by CI): one directory per case
  under `plugins/<plugin>/evals/`, with the prompt in `prompt.md` and one grader per file in `graders/` (mostly
  regexes on the answer, an LLM rubric where a regex cannot judge). In the `prompt.md` frontmatter, `tags` names the
  skill or agent the case covers and `plugins` loads the plugin and its dependencies (`mk-java`), relative to the case
  directory. The eval therefore runs from the repository root, with `--eval-dir` pointing at the plugin's cases. The reviewer cases
  copy a small project with seeded violations (`fixture/`) into the sandbox through `scaffold.sh`. Every case also
  runs without the plugins, so the report shows what they add.

The [`examples`](.github/workflows/examples.yml) workflow builds every piece of Java in the repository:

- the example projects (`mvn verify`);
- the eval fixtures (`mvn verify`): their violations are about style and architecture, the code must build and its tests
  pass;
- the templates and snippets of the skills. `tests/check_skill_templates.py` checks that the Helidon templates are still
  copies of the Helidon examples, and turns the Spring templates and every `SKILL.md` snippet into Maven projects. The
  `*IT` templates are compiled, not run. A new snippet needs its context in `tests/skill_snippet_contexts.txt`.

```bash
python3 tests/check_skill_templates.py /tmp/skill-java   # then `mvn test` in each directory it prints (empty directory)
python3 tests/check_plugin.py
python3 -m unittest discover -s tests -v                        # the shared-block check
python3 -m unittest discover -s plugins/mk-plantuml/tests -v    # checker of mk-plantuml (no Java, no PlantUML needed)
cargo test --manifest-path plugins/mk-plantuml/plantroute/Cargo.toml    # the plantroute CLI (no Java, no PlantUML needed)
claude plugin eval . --eval-dir plugins/mk-spring/evals --scaffold --no-publish     # one plugin, 3 runs per case, with and without it
claude plugin eval . --eval-dir plugins/mk-spring/evals --scaffold --no-publish --case 'spring-testing-*' --runs 1 --ablation none   # quick iteration
```

When adding a skill or agent, add at least one eval case tagged with its name and mention it in the README of its plugin (`check_plugin.py` fails otherwise). Keep each plugin README up to date when the plugin changes.

## Versioning

Each plugin follows [Semantic Versioning](https://semver.org/). Its version lives in its own
`plugins/<plugin>/.claude-plugin/plugin.json` and is bumped on every release of that plugin:

- **MAJOR**: breaking change (renamed or removed skill/agent, changed behavior users rely on)
- **MINOR**: new skill or agent, backwards-compatible
- **PATCH**: backwards-compatible fixes and wording improvements

Current versions: `mk-java` `0.2.1`, `mk-spring` `0.2.0`, `mk-spring-modules` `0.1.0`, `mk-helidon` `0.2.0`, `mk-plantuml` `0.3.1` (initial development, anything may change;
they continue the numbering of the former single plugin `mk-claude-plugin`, last at `0.0.4`).

## References

- Claude Code docs: [Create a plugin](https://code.claude.com/docs/en/plugins/create.md), [Plugins reference](https://code.claude.com/docs/en/plugins-reference.md), [Plugin dependencies](https://code.claude.com/docs/en/plugins/dependencies.md), [Create a marketplace](https://code.claude.com/docs/en/plugin-marketplaces.md), [Host and maintain a marketplace](https://code.claude.com/docs/en/plugins/host-marketplace.md), [Subagents](https://code.claude.com/docs/en/sub-agents.md)
- Claude Code: [Plugins reference](https://code.claude.com/docs/en/plugins/manifest-reference.md) (`${CLAUDE_PLUGIN_ROOT}` in agent content)
- Tom Hombergs, *Get Your Hands Dirty on Clean Architecture* (Packt): package layout of the first edition, as in the book repository [`thombergs/buckpal`, branch `single-module`](https://github.com/thombergs/buckpal/tree/single-module)
- Vaughn Vernon, *Implementing Domain-Driven Design* (Addison-Wesley, 2013): application services vs. domain services
- Java interface naming: [Baeldung, Java interface naming conventions](https://www.baeldung.com/java-interface-naming-conventions)
- Spring Boot: [REST clients (`RestClient`)](https://docs.spring.io/spring-boot/reference/io/rest-client.html), [Testing Spring Boot applications](https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html), [4.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)
- Helidon 27: [documentation](https://helidon.io/docs/core/v27/) (Markdown sources in [`helidon-io/helidon`, tag 27.0.3, `docs/`](https://github.com/helidon-io/helidon/tree/27.0.3/docs)), [upgrade guide from 4.x](https://helidon.io/docs/core/v27/guides/upgrade/27), [examples, branch `helidon-27.x`](https://github.com/helidon-io/helidon-examples/tree/helidon-27.x), release model in the [CHANGELOG](https://github.com/helidon-io/helidon/blob/main/CHANGELOG.md) (Helidon 27 entry)
- WireMock: [Spring Boot integration](https://wiremock.org/docs/spring-boot/); known h2c issue with the JDK HTTP client and the standalone WireMock: [#2637](https://github.com/wiremock/wiremock/issues/2637), [#3577](https://github.com/wiremock/wiremock/issues/3577)

## License

See [LICENSE](LICENSE).
