# mk-plantuml

Redraws and verifies the arrows of PlantUML diagrams. PlantUML places and draws the boxes; the `plantroute` CLI throws
away its arrows and recomputes all of them; an agent and a Python script then check the SVG. It is independent of the
Java plugins.

| Type | Name | Invocation | Purpose |
| ---- | ---- | ---------- | ------- |
| Skill | `plantroute` | `/mk-plantuml:plantroute` | Runs the `plantroute` CLI on `.puml` files, then has the checker verify the result |
| Agent | `plantuml-svg-checker` | `mk-plantuml:plantuml-svg-checker` | Read-only verification of an SVG generated from a PlantUML diagram |
| CLI | `plantroute` | `tools/plantroute` (relative to the plugin folder) | Rust program that reroutes the arrows (source in `plantroute/`) |
| Script | `check_svg.py` | `scripts/check_svg.py` | Python 3 checker (standard library only), usable alone |

## Requirements

| For | You need |
| --- | -------- |
| Running `plantroute` | macOS or Linux (the launcher is a shell script), Rust 1.85 or newer (`cargo`) for the first build, access to crates.io the first time, Java and PlantUML |
| PlantUML | `PLANTUML_JAR` (path of `plantuml.jar`), or `--plantuml PATH`, or `./plantuml.jar`, or a `plantuml` command on the `PATH` |
| Graphviz | Needed by the default engine, not with `--engine smetana` |
| The checker script | Python 3 only |
| Looking at the picture (optional) | A rasterizer: `rsvg-convert`, `inkscape`, ImageMagick or `cairosvg` |

## Install

In a Claude Code session:

```
/plugin marketplace add McKratt/mk-claude-plugin
/plugin install mk-plantuml@mckratt-plugins
```

Claude Code copies the plugin to `~/.claude/plugins/cache/mckratt-plugins/mk-plantuml/<version>/` (the *plugin folder*
below; the commands run from anywhere). To try the plugin from a clone of the repository instead:
`claude --plugin-dir plugins/mk-plantuml`.

The first call of the launcher builds the Rust program with `cargo` (about a minute) into `~/.cache/mk-plantuml/target`
(`XDG_CACHE_HOME` and `PLANTROUTE_TARGET_DIR` change that folder); later calls only check that the build is up to date.
The build is kept outside the plugin folder, which is replaced on every plugin update. A binary is not committed: it
would only run on the platform it was built on.

To use a bare `plantroute` command, or a binary you built yourself:

```bash
cargo install --path ~/.claude/plugins/cache/mckratt-plugins/mk-plantuml/<version>/plantroute    # a `plantroute` command on the PATH
PLANTROUTE_BIN=/absolute/path/to/plantroute <plugin folder>/tools/plantroute file.puml            # the launcher runs that binary, no build
```

With [mise](https://mise.jdx.dev), put the launcher on the `PATH` of a project, without installing anything, by adding to
the `mise.toml` of that project:

```toml
[env]
_.path = ["{{ exec(command='ls -d ~/.claude/plugins/cache/mckratt-plugins/mk-plantuml/* | sort -V | tail -1') }}/tools"]
```

Run `mise trust` once (the `exec` template needs a trusted file). In that project, `plantroute archi.puml` then works
and always uses the latest installed version of the plugin. mise refuses to load the file if the plugin is not
installed.

The launcher is in `tools/` and not in `bin/` because claude.ai and Cowork refuse to install a plugin with a top-level
`bin/` folder; whether the program can run there has not been tested.

## Usage

### The skill

Ask Claude to redraw, clean up, untangle or reroute the arrows of a diagram, or call `/mk-plantuml:plantroute`. The
skill checks that the launcher can run, runs `plantroute` on the `.puml` files, explains the exit code and the warnings,
then launches `plantuml-svg-checker` on every `*.routed.svg` written and reports its verdict next to the `plantroute`
summary line. If the two disagree it says so. It never edits your `.puml` to make `plantroute` succeed.

### The CLI

In the examples, `plantroute` is the command installed by `cargo install` above, or `<plugin folder>/tools/plantroute`.

```sh
plantroute archi.puml                   # writes archi.routed.svg next to the source
plantroute -o build docs/*.puml         # into build/, one SVG per @startuml block
plantroute -s octo archi.puml           # 45-degree segments allowed: shorter arrows
plantroute --engine smetana archi.puml  # no Graphviz needed
plantroute - < archi.puml > archi.svg   # standard input to standard output
```

From the skill the program is run as `"${CLAUDE_PLUGIN_ROOT}/tools/plantroute"`. Main options: `-o DIR` output folder,
`-s ortho|octo` arrow shape, `-e file|dot|smetana` engine that places the boxes, `-p PATH` `plantuml.jar` or command,
`--through-packages` lets arrows cross packages they do not concern, `--pitch PX` distance between parallel arrows (6
or more, default 10), `--bend PX` and `--crossing PX` how much longer an arrow may be to avoid a bend or a crossing,
`--effort S` improvement time in seconds (default 10), `-v` shows the failed attempts. `plantroute --help` lists them
all.

| Exit code | Meaning |
| --------- | ------- |
| 0 | every diagram was written |
| 1 | at least one diagram failed, nothing is written for it (PlantUML refused the source, or an arrow found no way through) |
| 2 | bad argument, missing file, PlantUML not found |
| 127 | from the launcher only: no `cargo`, or the build failed |

**Guarantees** in a file written by `plantroute`, rechecked on the final drawing: no two arrows share a piece of path
(parallel ones are `--pitch` px apart); no arrow goes through a box, package, title or label it does not concern; arrows
cross only at right angles. If a rule cannot be kept, the boxes are spread and the computation starts again; if that is
not enough, nothing is written.

**Not guaranteed**: zero crossings (some graphs are not planar), the shortest possible length, the best placement of the
boxes (it comes from PlantUML).

**Limits**: class, object, component, deployment, use case and state diagrams only (no sequence or activity diagrams);
`!pragma layout elk` is not supported (use `--engine dot`); a link to a member (`A::field --> B`) is drawn to the whole
box, with a warning; a box with more arrows than attachment points is refused. Tested with PlantUML 1.2026.8. The
[`plantroute` README](plantroute/README.md) (in French) gives the design and the source layout.

### The agent

`plantuml-svg-checker` is read-only: it never regenerates a diagram nor edits a file; Bash is for the checker script,
`command -v`, `mktemp -d` and a rasterizer writing into a temporary directory. Claude launches it after the skill, and
its description asks Claude to use it after any SVG generation (`plantuml -tsvg`, an MCP tool, a script). It:

1. runs `scripts/check_svg.py` on all the files, in `strict` mode for a `plantroute` file and `lenient` mode for a
   file PlantUML drew alone;
2. looks at the rendered picture when a rasterizer is installed (text readable, labels next to their arrow, arrow heads
   at the right end), and says "not looked at" otherwise;
3. compares the SVG with the `.puml` source when it is known;
4. reports **PASS**, **FAIL** or **INCONCLUSIVE** per file, with its errors, warnings, observations and a "Could not
   verify" section. It only suggests fixes (re-run `plantroute`, change `--pitch` or `--engine`, fix the line of the
   source); it runs none of them.

### The checker script

```bash
python3 <plugin folder>/scripts/check_svg.py diagram.svg      # exit code 0 without error, 1 with at least one, 2 bad option
```

Options: `--json`, `--mode auto|strict|lenient`, `--pitch PX`, `--allow-through-packages`.

What it looks at: the file is a well-formed SVG and not PlantUML's error picture; it has a size and a viewBox and nothing
is clipped; boxes do not overlap; every arrow joins boxes that exist; and, for diagrams with arrows, the guarantees of
`plantroute` (shared paths, spacing of parallel arrows, arrows through a box, package, title or label, oblique
crossings). These arrow rules are **errors** on straight-line arrows (how `plantroute` writes them) and **warnings** on
the curves PlantUML draws by itself, which promises none of them; shared paths and spacing cannot be tested on curves
and the report says so. The checks are geometric (boxes by their drawn outline, texts by an estimated size) and do not
replace looking at the picture. Sequence and activity diagrams have no arrows to check.

## Tests

These run from a clone of the repository (the unit tests and the Rust tests are not meant for the installed copy):

```bash
python3 -m unittest discover -s plugins/mk-plantuml/tests -v                       # checker script (no Java, no PlantUML)
cargo test --manifest-path plugins/mk-plantuml/plantroute/Cargo.toml               # plantroute (no Java, no PlantUML)
```

## Layout

```
.claude-plugin/plugin.json      # manifest (name, version)
skills/plantroute/SKILL.md
agents/plantuml-svg-checker.md
tools/plantroute                # launcher: builds the Rust source on first use, then runs it
plantroute/                     # Rust source of the CLI (Cargo.toml, src/, examples/, README.md in French)
scripts/check_svg.py            # SVG checker, standard library only
tests/test_check_svg.py         # unit tests of the checker
evals/                          # eval cases run by `claude plugin eval`
```
