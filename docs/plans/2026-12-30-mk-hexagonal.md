# Plan: extract `mk-hexagonal` from `mk-spring` and `mk-helidon`

## Why

`hexagonal-spring` and `hexagonal-helidon` teach the same architecture (Hombergs, first-edition layout, Vernon's
application services). Ports, commands, bounded contexts, `common` and the rich domain model are written twice, almost
word for word, and so are the checks of their two reviewers. A rule should be fixed in one place.

## Target

```
mk-java              Java 25 and testing rules (unchanged)
mk-hexagonal         NEW: the architecture rules, no framework
mk-spring            Spring wiring, transactions, adapters, templates, testing  -> mk-java, mk-hexagonal
mk-helidon           Helidon wiring, transactions, adapters, templates          -> mk-java, mk-hexagonal
mk-spring-modules    unchanged: other conventions (ports in the domain, no incoming port)
```

This is a move, not a change of rules. Where the Spring and Helidon wordings differ on a shared rule, pick one and list
the difference in the pull request.

Not doing: a framework-free reviewer agent, a shared template set, any change to `mk-spring-modules` or `examples/`.

## Checked beforehand

A plugin agent can preload a skill of another plugin. Tested on Claude Code 2.1.358 with two throwaway plugins: an
agent with `skills: [spike-rules:house-rules]` in its frontmatter answered with a code found only in that skill, and the
same agent without the field answered that it had none. Both plugins were loaded with `--plugin-dir`: installation
through a marketplace is checked in step 4.

## Who holds which rule

| Rule | `mk-hexagonal` | Stays in `mk-spring` / `mk-helidon` |
| --- | --- | --- |
| Package structure | the tree and the layout of a hexagon | adapter packages of the framework |
| Dependencies point inward | direction, no framework or ORM or JSON in the core | what `application` may still use (`@Transactional`, method security / nothing) |
| Incoming ports, outgoing ports, commands | all | |
| Application and domain services | role, no business rule | transaction boundary (`@Transactional` / `TransactionRunner`), how they are created |
| Adapters own their models, mapping | all | |
| Adapter visibility, wiring, configuration | | all |
| Bounded contexts | port + `*DomainAdapter` + incoming port only | wiring, shared transaction and schemas (Helidon) |
| Other applications | port, public API, no compile-time dependency | `RestClient` / `WebClient` |
| `common` | all | `DbTransactions` exception (Helidon) |
| Naming | ports, services, adapters | framework classes |
| Rich domain and value objects | all | |
| Domain events | plain records, published through an outgoing port | the publisher and listener |

Rules are cited by name, never by number: replace every "rule 7" style reference while moving.

## Steps, one commit each

1. **Baseline.** On `main`, run the evals of `mk-spring` and `mk-helidon` with `--runs 3 --ablation none` and keep both
   reports.
2. **`plugins/mk-hexagonal` 0.1.0.** `plugin.json`, `README.md`, skill `hexagonal` (the left column, plus a short
   "Reviewing" section saying what is a violation and what is an observation). Its description covers a Java project
   with no framework, and being loaded by the framework skills. Evals: one plain-Java case, one `negative`. Add it to
   the marketplace, the root `README.md` and the matrix of `plugin.yml`.
3. **`mk-spring` 0.3.0, then `mk-helidon` 0.3.0** (one commit each):
   - add the dependency;
   - the skill starts by loading `mk-hexagonal:hexagonal` (as it already points to `java25`) and keeps the right column
     and its templates;
   - the reviewer gets `skills: [mk-hexagonal:hexagonal]` and keeps only the framework checks;
   - every eval case lists `mk-hexagonal` in `plugins` (`check_plugin.py` requires direct dependencies), and the
     architecture cases get a grader proving the shared skill was loaded.
4. **Verify.**
   - `python3 tests/check_plugin.py`, `claude plugin validate` on the marketplace and each plugin,
     `python3 tests/check_skill_templates.py <empty directory>`;
   - same eval command as step 1: no case scores lower than its baseline;
   - with an empty `CLAUDE_CONFIG_DIR`: add the local marketplace, install `mk-spring`, check `mk-hexagonal` came with
     it; then the same as an update from 0.2.0.

## Risks

- **A skill cannot preload another one**, unlike an agent: the main session loads `hexagonal` only because the
  framework skill says so. The new grader measures it. If it is unreliable, stop and keep the duplication.
- **Quality can drop** when rules are spread over two files. Hence the baseline.
- **Existing users** get a new dependency on update. Not verified yet that an update installs it (step 4).
- **Cost:** two eval passes of about ten cases, three runs each, are real paid sessions, in the order of 5 to 10 USD a
  pass (estimated from 0.06 to 0.39 USD per run observed on `mk-spring-modules`).
