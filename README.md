# mk-claude-plugin

A Claude Code marketplace (`mckratt-plugins`) with three plugins for Java projects and one for PlantUML diagrams:

| Plugin | Depends on | Contents |
| ------ | ---------- | -------- |
| `mk-java` | | Java skills and agents shared by the other plugins |
| `mk-spring` | `mk-java` | Spring Boot skills and agents |
| `mk-helidon` | `mk-java` | Helidon SE 4.x (LTS) skills and agent |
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
| `mk-helidon` | Skill | `hexagonal-helidon` | `/mk-helidon:hexagonal-helidon` | Structure a Helidon SE 4.x (LTS) / Java 25 project following the same book, wired by hand without a container |
| `mk-helidon` | Agent | `helidon-hexagonal-reviewer` | `mk-helidon:helidon-hexagonal-reviewer` | Read-only review of a Helidon codebase against the `hexagonal-helidon` rules |
| `mk-plantuml` | Skill | `plantroute` | `/mk-plantuml:plantroute` | Runs the `plantroute` CLI on `.puml` files (PlantUML places the boxes, plantroute recomputes every arrow and writes `NAME.routed.svg`), explains its exit code and options, then has `plantuml-svg-checker` verify the result |
| `mk-plantuml` | Agent | `plantuml-svg-checker` | `mk-plantuml:plantuml-svg-checker` | Read-only verification of an SVG just generated from a PlantUML diagram (`plantuml -tsvg`, [`plantroute`](#plantuml-svg-verification)): error picture, size and viewBox, overlapping boxes, arrows that overlap, cross a box, a package, a title or a label, or cross obliquely, then a look at the rendered picture. Launched by the `plantroute` skill, or by Claude after any SVG generation |

## Install

In a Claude Code session, add the marketplace, then install the plugin of your framework; `mk-java` is installed with
it as a dependency:

```
/plugin marketplace add McKratt/mk-claude-plugin
/plugin install mk-spring@mckratt-plugins
/plugin install mk-helidon@mckratt-plugins
/plugin install mk-plantuml@mckratt-plugins     # independent of the Java plugins
```

To share it with everyone working in a repository, run from that repository's shell and commit the `.claude/settings.json` they write:

```bash
claude plugin marketplace add McKratt/mk-claude-plugin --scope project
claude plugin install mk-spring@mckratt-plugins --scope project   # or mk-helidon
```

The former single plugin `mk-claude-plugin` no longer exists: uninstall it (`/plugin uninstall mk-claude-plugin@mckratt-plugins`)
and install the new ones.

## PlantUML SVG verification

The `mk-plantuml` plugin runs the `plantroute` CLI and checks every SVG generated from a PlantUML diagram. It has four parts:

- **A skill**, `/mk-plantuml:plantroute`: the part that **runs** the CLI. It checks that `plantroute` and PlantUML are
  available, runs `plantroute` on the `.puml` files (options, exit codes, limits), then hands the written
  `*.routed.svg` to the agent below.
- **The `plantroute` CLI**: its Rust source is in `plugins/mk-plantuml/plantroute/` (see its own README for what it
  guarantees and its options) and `plugins/mk-plantuml/bin/plantroute` is a launcher. While the plugin is enabled, Claude
  Code puts `bin/` on the `PATH` of the Bash tool, so `plantroute file.puml` is a bare command. The first call builds the
  program with `cargo` (Rust 1.85 or newer, about a minute) into `~/.cache/mk-plantuml/target` and later calls reuse it;
  running it needs Java and PlantUML (`PLANTUML_JAR`, or `plantuml` on the `PATH`). macOS and Linux (the launcher is a shell
  script). Outside Claude Code: `plugins/mk-plantuml/bin/plantroute file.puml`, or `cargo install --path plugins/mk-plantuml/plantroute`.
  A binary is not committed: it would only run on the platform it was built on.
- **An agent**, `mk-plantuml:plantuml-svg-checker` (read-only except for running the checker and a rasterizer in a
  temporary directory): runs the checker script, looks at the rendered picture when a rasterizer
  (`rsvg-convert`, `inkscape`, ImageMagick, `cairosvg`) is installed, compares the SVG with the `.puml` source, and
  reports **PASS**, **FAIL** or **INCONCLUSIVE** per file with what it could not verify. Its description asks Claude to
  use it proactively after any SVG generation (`plantuml -tsvg`, an MCP tool, a script), not only after the skill.
- **A checker script**, `scripts/check_svg.py` (Python 3, standard library only), usable alone:
  `python3 plugins/mk-plantuml/scripts/check_svg.py diagram.svg` (exit code 0 without error, 1 with at least one).

What the checker looks at: the file is a well-formed SVG and not PlantUML's error picture (no `data-diagram-type`, and
texts such as `Syntax Error?` and `[From file.puml (line N) ]`, as drawn by PlantUML 1.2026.10); it has a size and a
viewBox and nothing is clipped; boxes do not overlap; every arrow joins boxes that exist; and, for diagrams with arrows,
the guarantees of the `plantroute` CLI: no two arrows share a piece of path, parallel arrows are at least 6 px apart
(`--pitch` raises that), no arrow goes through a box, a package, a title or a label it does not concern
(`--allow-through-packages` lifts the package rule), arrows cross only at right angles. These rules are **errors** on
straight-line arrows, which is how `plantroute` writes them (rounded corners included), and **warnings** on the curves
PlantUML draws by itself, which promises none of them; shared pieces of path and spacing cannot be tested on curves and
the report says so. `plantroute` does not promise zero crossings, the shortest length or the best box placement, so
the checker does not test them.

Limits: `claude.ai` and Cowork do not install a plugin that has a top-level `bin/` folder (Claude Code docs, plugin
components); the checks are geometric (boxes are tested by their drawn outline, texts by
an estimated size) and do not replace looking at the picture; sequence and activity diagrams have no arrows to check.

## Layout

```
.claude-plugin/marketplace.json            # makes this repository a marketplace listing the plugins
plugins/<plugin>/.claude-plugin/plugin.json # manifest of each plugin (name, version, dependencies)
plugins/<plugin>/skills/<name>/SKILL.md    # one directory per skill
plugins/<plugin>/skills/<name>/references/ # supporting files a skill reads on demand (for example templates.md)
plugins/<plugin>/agents/<name>.md          # one file per subagent
plugins/<plugin>/scripts/                  # scripts of a plugin (mk-plantuml: the SVG checker)
plugins/<plugin>/bin/                      # executables put on the PATH of the Bash tool (mk-plantuml: the plantroute launcher)
plugins/<plugin>/tests/                    # unit tests of a plugin's scripts (mk-plantuml), run with `python3 -m unittest`
plugins/<plugin>/evals/<case>/             # eval cases of its skills and agents (prompt.md + graders/), run by `claude plugin eval`
tests/check_plugin.py                      # static checks: manifests, frontmatter, links, README, eval coverage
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

Two levels, both run by the [`plugin`](.github/workflows/plugin.yml) workflow:

- **Static checks** (free, every push): `claude plugin validate` on the marketplace and each plugin, and
  `python3 tests/check_plugin.py`. The script fails if a skill or agent has no eval case tagged with its name, if a
  plugin has no case tagged `negative`, or if a case does not load its plugin and the plugin's dependencies. The unit
  tests of `mk-plantuml` (its checker script) run there too.
- **Evals** (real Claude sessions, on pull requests and on demand, one matrix job per plugin): one directory per case
  under `plugins/<plugin>/evals/`, with the prompt in `prompt.md` and one grader per file in `graders/` (mostly
  regexes on the answer, an LLM rubric where a regex cannot judge). In the `prompt.md` frontmatter, `tags` names the
  skill or agent the case covers and `plugins` loads the plugin and its dependencies (`mk-java`), relative to the case
  directory. The eval therefore runs from the repository root, with `--eval-dir` pointing at the plugin's cases. The reviewer cases
  copy a small project with seeded violations (`fixture/`) into the sandbox through `scaffold.sh`. Every case also
  runs without the plugins, so the report shows what they add. The workflow needs the repository secret
  `ANTHROPIC_API_KEY`; without it the eval jobs are skipped with a warning.

```bash
python3 tests/check_plugin.py
python3 -m unittest discover -s plugins/mk-plantuml/tests -v    # checker of mk-plantuml (no Java, no PlantUML needed)
cargo test --manifest-path plugins/mk-plantuml/plantroute/Cargo.toml    # the plantroute CLI (no Java, no PlantUML needed)
claude plugin eval . --eval-dir plugins/mk-spring/evals --scaffold --no-publish     # one plugin, 3 runs per case, with and without it
claude plugin eval . --eval-dir plugins/mk-spring/evals --scaffold --no-publish --case 'spring-testing-*' --runs 1 --ablation none   # quick iteration
```

When adding a skill or agent, add at least one eval case tagged with its name.

## Versioning

Each plugin follows [Semantic Versioning](https://semver.org/). Its version lives in its own
`plugins/<plugin>/.claude-plugin/plugin.json` and is bumped on every release of that plugin:

- **MAJOR**: breaking change (renamed or removed skill/agent, changed behavior users rely on)
- **MINOR**: new skill or agent, backwards-compatible
- **PATCH**: backwards-compatible fixes and wording improvements

Current versions: `mk-java` `0.2.0`, `mk-spring` `0.1.0`, `mk-helidon` `0.0.6`, `mk-plantuml` `0.3.0` (initial development, anything may change;
they continue the numbering of the former single plugin `mk-claude-plugin`, last at `0.0.4`).

## References

- Claude Code docs: [Create a plugin](https://code.claude.com/docs/en/plugins/create.md), [Plugins reference](https://code.claude.com/docs/en/plugins-reference.md), [Plugin dependencies](https://code.claude.com/docs/en/plugins/dependencies.md), [Create a marketplace](https://code.claude.com/docs/en/plugin-marketplaces.md), [Host and maintain a marketplace](https://code.claude.com/docs/en/plugins/host-marketplace.md), [Subagents](https://code.claude.com/docs/en/sub-agents.md)
- Claude Code: [Plugins reference](https://code.claude.com/docs/en/plugins/manifest-reference.md) (`${CLAUDE_PLUGIN_ROOT}` in agent content), [Plugin components](https://code.claude.com/docs/en/plugins/components.md) (`bin/` on the `PATH`)
- Tom Hombergs, *Get Your Hands Dirty on Clean Architecture* (Packt): package layout of the first edition, as in the book repository [`thombergs/buckpal`, branch `single-module`](https://github.com/thombergs/buckpal/tree/single-module)
- Vaughn Vernon, *Implementing Domain-Driven Design* (Addison-Wesley, 2013): application services vs. domain services
- Java interface naming: [Baeldung, Java interface naming conventions](https://www.baeldung.com/java-interface-naming-conventions)
- Spring Boot: [REST clients (`RestClient`)](https://docs.spring.io/spring-boot/reference/io/rest-client.html), [Testing Spring Boot applications](https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html), [4.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)
- Helidon 4.x (LTS): [documentation](https://helidon.io/docs/v4/) (Markdown sources in [`helidon-io/helidon`, tag 4.5.6, `docs/`](https://github.com/helidon-io/helidon/tree/4.5.6/docs)), [examples, branch `helidon-4.x`](https://github.com/helidon-io/helidon-examples/tree/helidon-4.x), LTS status in the [CHANGELOG](https://github.com/helidon-io/helidon/blob/main/CHANGELOG.md) (Helidon 27 entry)
- WireMock: [Spring Boot integration](https://wiremock.org/docs/spring-boot/); known h2c issue with the JDK HTTP client and the standalone WireMock: [#2637](https://github.com/wiremock/wiremock/issues/2637), [#3577](https://github.com/wiremock/wiremock/issues/3577)

## License

See [LICENSE](LICENSE).
