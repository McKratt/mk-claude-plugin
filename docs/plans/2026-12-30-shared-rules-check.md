# Plan: keep the rules shared by `mk-spring` and `mk-helidon` identical

## Why

`hexagonal-spring` and `hexagonal-helidon` teach the same architecture, and so do their two reviewers. The shared rules
are written twice and have already drifted apart.

## Approach

Mark the shared blocks in both files and let a check fail when two copies differ. A fix is still typed twice, but it
cannot be forgotten on one side.

A shared `mk-hexagonal` plugin was considered and set aside: identical sentences are only a quarter to a third of the
skills and under half of the reviewers (rough script count), and it would add a plugin, a dependency and a second skill
that must load at run time. Reconsider it if the rules are wanted for Java with no framework, or for a third framework.

`mk-spring-modules` is not concerned: its conventions differ on purpose.

## To decide first: the differences

Line numbers are those of each `SKILL.md` on `main`.

| Rule | `hexagonal-spring` | `hexagonal-helidon` | Proposed |
| --- | --- | --- | --- |
| An outgoing port returns `Optional`, never `null` | 101 | absent | share |
| No Bean Validation, commands validate themselves | 108 | absent | share |
| Adapters call the incoming port, never `application/service` | 95-96, every adapter | 151, web adapters only | share the Spring wording |
| `restore` skips the creation rules on purpose | 167-168 | absent, though the templates use it | share |
| `@NullMarked` on the core packages | 89-90, "recommended" | 109, "Mark" | share "recommended" |
| Domain events: records published through an outgoing port | 169-174 | absent | keep in Spring until Helidon has a template for them |
| Authorization | 86 and 114, annotations | 107, outgoing port | keep apart: framework specific |

Each rule shared into Helidon changes what `mk-helidon` asks for. Check that its templates, `examples/helidon-*` and its
reviewer fixture follow it.

## The check

In `tests/check_plugin.py`, which the `plugin` workflow already runs:

- a block starts with `<!-- shared: NAME -->` and ends with `<!-- /shared -->`, in any `SKILL.md` or agent file;
- every file holding `NAME` must have the same text, ignoring the number that starts a list item (the same rule is 13 in
  one skill and 15 in the other);
- it fails on a block found in one file only, or left open, and names the block and the files.

Inside a block, cite another rule by name, not by number.

## Blocks

| Files | Blocks |
| --- | --- |
| the two skills | incoming ports, outgoing ports, commands, adapter models, bounded contexts, other applications, `common`, rich domain |
| the two reviewers | ports, input models, rich domain, mapping, bounded contexts, `common`, how to report |

What names a framework (transactions, wiring, HTTP client, shared transaction, skill names) stays outside the blocks.

## Steps, one commit each

1. The check, and a paragraph about it under "Tests" in the root `README.md`.
2. The two skills: apply the decisions above, align the wording, add the markers.
3. The two reviewers: same.

`mk-spring` and `mk-helidon` go to 0.2.1, in their `plugin.json` and in the root `README.md`.

## Verification

- `python3 tests/check_plugin.py` passes, then fails when one word is changed on one side only.
- `claude plugin validate` on the marketplace and both plugins.
- `python3 tests/check_skill_templates.py <empty directory>`.
- Locally, once, because `mk-helidon` gets new rules (evals do not run in CI):
  `claude plugin eval . --eval-dir plugins/<plugin>/evals --scaffold --no-publish --runs 1 --ablation none`
  for `mk-spring` and `mk-helidon`.
