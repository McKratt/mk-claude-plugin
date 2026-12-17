#!/usr/bin/env python3
"""PostToolUse hook (matcher: Bash): notices that a command generated an SVG from a PlantUML diagram.

Claude Code sends the event as JSON on stdin. When the Bash command ran PlantUML to produce SVG (`plantuml -tsvg ...`,
`java -jar plantuml.jar -tsvg ...`) or ran `plantroute` (which always writes SVG), the script looks for the SVG files
the command wrote and answers with `hookSpecificOutput.additionalContext`, which Claude Code adds to the conversation
next to the tool result. The text names the files and the plantuml-svg-checker agent that verifies them.
Any other command: no output, exit 0. The hook never blocks anything. Standard library only.
"""

import json
import os
import re
import shlex
import sys
import time
from pathlib import Path

AGENT = "mk-plantuml:plantuml-svg-checker"
SOURCE_SUFFIXES = (".puml", ".plantuml", ".pu", ".wsd", ".iuml", ".uml")
FRESH_SECONDS = 180  # an .svg next to the sources counts as just generated if it is this recent
MAX_FILES = 20
OUT_FLAGS = ("-o", "-output", "--out", "--output-dir")  # plantuml: -o / --output-dir; plantroute: -o / --out


def words(command):
    try:
        return shlex.split(command, comments=False, posix=True)
    except ValueError:
        return command.split()


def asks_for_svg(tokens):
    """-tsvg, --svg, or --format svg (-f svg, --format=svg): the ways PlantUML is told to write SVG."""
    for i, t in enumerate(tokens):
        flag, _, value = t.partition("=")
        if t.startswith("-tsvg") or t == "--svg":
            return True
        if flag in ("-f", "--format", "-t") and (value or (tokens[i + 1] if i + 1 < len(tokens) else "")).lower().startswith("svg"):
            return True
    return False


def runs_plantuml_svg(tokens):
    """plantroute always writes SVG; PlantUML does when it is told to."""
    names = [Path(t).name.lower() for t in tokens]
    if any(n in ("plantroute", "plantroute.exe") for n in names):
        return True
    plantuml = any(n == "plantuml" or n.startswith("plantuml") and n.endswith((".jar", ".exe", ".sh")) for n in names)
    return plantuml and asks_for_svg(tokens)


def printed_svg(response):
    """SVG paths in the command's own output: plantroute prints `-> folder/name.routed.svg` for each file it writes."""
    if isinstance(response, dict):
        response = f"{response.get('stdout', '')}\n{response.get('stderr', '')}"
    return re.findall(r"[^\s\"'<>|]+\.svg\b", response if isinstance(response, str) else "")


def candidates(tokens, cwd, output=""):
    """SVG files the command named or printed, plus fresh SVG files in the folders it wrote to."""
    base = Path(cwd)
    resolve = lambda p: (base / p).resolve() if not os.path.isabs(p) else Path(p).resolve()
    explicit, folders = [resolve(p) for p in printed_svg(output)], {base.resolve()}
    for i, t in enumerate(tokens):
        flag, _, value = t.partition("=")
        if flag in OUT_FLAGS:
            out = value or (tokens[i + 1] if i + 1 < len(tokens) else "")
            if out and not out.startswith("-"):
                folders.add(resolve(out))
        text = t.lstrip(">")
        if text.lower().endswith(".svg"):
            explicit.append(resolve(text))
        elif text.lower().endswith(SOURCE_SUFFIXES):
            folders.add(resolve(text).parent)
    # PlantUML's -o may be relative to the source file: look there too
    sources = [resolve(t).parent for t in tokens if t.lower().endswith(SOURCE_SUFFIXES)]
    for i, t in enumerate(tokens):
        if t in OUT_FLAGS and i + 1 < len(tokens) and not os.path.isabs(tokens[i + 1]):
            folders.update((s / tokens[i + 1]).resolve() for s in sources)
    now = time.time()
    found = [p for p in explicit if p.is_file()]
    for folder in folders:
        if folder.is_dir():
            found += [p for p in folder.glob("*.svg") if p.is_file() and now - p.stat().st_mtime <= FRESH_SECONDS]
    unique = list(dict.fromkeys(found))
    return sorted(unique, key=lambda p: -p.stat().st_mtime)[:MAX_FILES]


def message(files, script, command):
    if files:
        listing = "\n".join(f"- {f}" for f in files)
        where = f"SVG files written or updated by this command:\n{listing}\n"
    else:
        where = ("No SVG file could be located from the command line (the picture may have gone to standard output "
                 "or to a path the command line does not show).\n")
    flags = []
    if "--through-packages" in command:
        flags.append("--allow-through-packages")
    pitch = re.search(r"--pitch[ =]+(\d+(?:\.\d+)?)", command)
    if pitch:
        flags.append(f"--pitch {pitch.group(1)}")
    return (
        "Convention of the mk-plantuml plugin: an SVG generated from a PlantUML diagram is verified by the "
        f"`{AGENT}` agent before the diagram is reported as done. The command above generated SVG from a PlantUML "
        f"diagram. {where}"
        f"Checker script: {script} (standard-library Python 3; `python3 {script} {' '.join(flags + ['FILE.svg...'])}`).\n"
        f"Agent to launch with the Agent tool: subagent_type `{AGENT}`; give it the files above, the command that "
        "produced them and the path of the checker script."
    )


def main():
    try:
        event = json.load(sys.stdin)
    except (ValueError, OSError):
        return 0
    if event.get("tool_name") != "Bash":
        return 0
    command = (event.get("tool_input") or {}).get("command") or ""
    if "plantuml" not in command.lower() and "plantroute" not in command.lower():
        return 0
    tokens = words(command)
    if not runs_plantuml_svg(tokens):
        return 0
    script = Path(os.environ.get("CLAUDE_PLUGIN_ROOT") or Path(__file__).resolve().parent.parent) / "scripts" / "check_svg.py"
    files = candidates(tokens, event.get("cwd") or os.getcwd(), event.get("tool_response") or "")
    print(json.dumps({"hookSpecificOutput": {"hookEventName": "PostToolUse", "additionalContext": message(files, script, command)}},
                     ensure_ascii=False))
    return 0


if __name__ == "__main__":
    sys.exit(main())
