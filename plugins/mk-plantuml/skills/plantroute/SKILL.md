---
name: plantroute
description: Use when asked to redraw, clean up, untangle or reroute the arrows of a PlantUML diagram, when the arrows of a generated PlantUML SVG overlap, run through boxes or labels or cross at odd angles, or when asked to run plantroute. Runs the plantroute CLI on the .puml files (it keeps PlantUML's boxes, recomputes every arrow and writes NAME.routed.svg), explains its exit code, then has the plantuml-svg-checker agent verify the result. Not for sequence or activity diagrams, which plantroute does not handle.
---

# plantroute

`plantroute` is a command-line tool that takes a PlantUML source (`.puml`), lets PlantUML place and draw the boxes,
throws away PlantUML's arrows, recomputes all of them and writes a new SVG. In the file it writes, no two arrows share
a piece of path (parallel ones are `--pitch` px apart), no arrow goes through a box, title, label or package it does
not concern, and arrows cross only at right angles. It rechecks these rules on the final drawing; if one cannot be
kept it widens the gaps between boxes and starts again, and if that is not enough it writes nothing and exits with 1.

It does **not** promise zero crossings (some graphs cannot be drawn without), the shortest possible length, or the best
placement of the boxes (that comes from PlantUML).

## 1. Check that it can run

- The program is run through the plugin's launcher, `"${CLAUDE_PLUGIN_ROOT}/tools/plantroute"` (use that full path in
  the Bash command; the folder is not on the `PATH`). It builds the Rust source in the plugin's `plantroute/` folder on
  the first call and only checks that the build is up to date afterwards. The first call takes about a minute, with
  build messages on stderr: give that Bash call a long timeout (the build can approach two minutes on a small machine).
  It also needs access to crates.io, which a restricted network or sandbox may refuse. `PLANTROUTE_BIN` (an absolute path)
  points the launcher at an already built `plantroute` instead.
- The launcher exits with 127 and says why when `cargo` is missing or the build fails: it needs Rust 1.85 or newer
  (https://rustup.rs). Tell the user that, do not look for another source of the program. macOS and Linux only (it is a
  shell script).
- Running it needs Java and PlantUML: `PLANTUML_JAR` (path of `plantuml.jar`), or `--plantuml PATH`, or `./plantuml.jar`,
  or a `plantuml` command on the `PATH`. With `--engine smetana` Graphviz is not needed; with the default engine (what
  the file asks for) it is, unless the file selects smetana itself.

## 2. Run it

Below, `plantroute` stands for `"${CLAUDE_PLUGIN_ROOT}/tools/plantroute"`: write the full path in the command.

```sh
plantroute archi.puml                         # writes archi.routed.svg next to the source
plantroute -o build docs/*.puml               # into build/, one SVG per @startuml block
plantroute -s octo archi.puml                 # 45-degree segments allowed: shorter arrows
plantroute --engine smetana archi.puml        # no Graphviz needed
plantroute - < archi.puml > archi.svg         # standard input to standard output
```

Options: `-o DIR` output folder; `-s ortho|octo` arrow shape (default `ortho`); `-e file|dot|smetana` engine that
places the boxes; `-p PATH` `plantuml.jar` or command; `--through-packages` lets arrows cross packages that do not
concern them; `--pitch PX` distance between parallel arrows (6 or more, default 10); `--bend PX` and `--crossing PX`
how much longer an arrow may be to avoid a bend or a crossing (0 = pure length, default 4 and 12); `--effort S` time
spent improving, in seconds (default 10); `-v` shows the failed attempts. Run `plantroute --help` for the exact list of
the installed version. Change an option only when the user asks for what it does; do not tune them blindly.

Never edit the `.puml` to make `plantroute` succeed unless the user asks for it; the source is theirs.

## 3. Read the result

| Exit code | Meaning | What to do |
| --------- | ------- | ---------- |
| 0 | every diagram was written | go to step 4 |
| 1 | at least one diagram failed, nothing is written for it | quote the message. `PlantUML refuse ce diagramme : ...` is a syntax error in the source: point at the line it gives. `pas de passage pour A -> B` means the arrow found no way through: run again with `-v` if it is not clear, and offer a **smaller** `--pitch` (6 is the minimum; a larger one makes routing harder), another `--engine`, or reorganising that part of the diagram. Do not claim success |
| 2 | bad argument, missing file, PlantUML not found | fix the command or tell the user what is missing |
| 127 | from the launcher: no `cargo`, or the build failed | tell the user what the launcher printed (Rust 1.85 or newer is needed) |

With several files, a file that cannot be read stops the whole run (exit 2): the files after it are not processed, so run them again.

The line printed per diagram gives the number of arrows, the crossings (all at 90 degrees), the length against the
floor the arrows would have alone, and whether the boxes had to be spread. Warnings (`attention : ...`) are repeated to
the user: an arrow aimed at a member (`A::field --> B`) is drawn to the whole box, and a note without a found target is
left unlinked.

Limits to state when they apply: class, object, component, deployment, use case and state diagrams only; `!pragma layout elk`
is not supported (use `--engine dot`); a box with more arrows than attachment points is refused.

## 4. Verify the SVG

Every SVG written is to be verified by the `plantuml-svg-checker` agent of this plugin (also after any other
generation of SVG from PlantUML in the conversation). Launch it with the Agent tool (`subagent_type: mk-plantuml:plantuml-svg-checker`), give it
the `.routed.svg` files from the `->` lines of the output and the command you ran, and report its verdict with the
`plantroute` summary line. If the checker disagrees with the summary line (`plantroute` says 0 collisions and the agent
finds one), say so plainly: do not pick one silently.
