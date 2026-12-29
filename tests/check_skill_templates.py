#!/usr/bin/env python3
"""Checks that the Java written in the skills is true, so that they do not teach code that fails.

The snippets of the SKILL.md and agent files are fragments: skill_snippet_contexts.txt gives each one the code around it,
and they are compiled together in one more project. A snippet without a context fails the check.

hexagonal-helidon says its templates are copied from the Helidon examples: each block must be found verbatim there, unless
its section says "not in the examples".

hexagonal-spring's templates are a simplified variant of the examples, so they are turned into Maven projects that CI
tests. The templates that are written twice (the JdbcClient alternative to the JPA adapter) go to a second project, where
the later version replaces the earlier one. A block without a `package` line is a fragment: it is listed, not compiled.
The *IT templates are compiled but not run: the templates are a catalogue of variants, not one application that starts.

Usage: python3 tests/check_skill_templates.py <output directory>, then `mvn test` in each directory printed.
"""

import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TEMPLATES = ROOT / "plugins/mk-spring/skills/hexagonal-spring/references/templates.md"
HELIDON_TEMPLATES = ROOT / "plugins/mk-helidon/skills/hexagonal-helidon/references/templates.md"
EXAMPLE = ROOT / "examples/single-context"  # its pom has every dependency the templates use

# Types the templates rely on without defining them: hypothetical ones, and the entry point every application has.
STUBS = [
    "package com.example.shop;\n"
    "@org.springframework.boot.autoconfigure.SpringBootApplication\n"
    "public class ShopApplication {\n"
    "    public static void main(String[] args) {\n"
    "        org.springframework.boot.SpringApplication.run(ShopApplication.class, args);\n"
    "    }\n"
    "}",
    "package com.example.shop.order.domain;\npublic record Customer(int previousOrderCount) {}",
    "package com.example.shop.order.application.port.in;\n"
    "public record SendCancellationNoticeCommand(com.example.shop.order.domain.OrderId orderId) {}",
    "package com.example.shop.order.application.port.in;\n"
    "public interface NotificationManagement { void sendCancellationNotice(SendCancellationNoticeCommand command); }",
]

TYPE = re.compile(r"^(?:@\w+(?:\(.*\))? )?(?:public |final |abstract |sealed )*"
                  r"(?:class|interface|record|enum|@interface) (\w+)", re.MULTILINE)


def java_blocks(markdown):
    return re.findall(r"^```java\n(.*?)^```", markdown, re.MULTILINE | re.DOTALL)


def strip_lines(source):
    return "\n".join(line.rstrip() for line in source.strip().splitlines())


def check_helidon():
    examples = [strip_lines(p.read_text(encoding="utf-8")) for p in ROOT.glob("examples/helidon-*/src/**/*.java")]
    drifted, checked = [], 0
    for section in re.split(r"^(?=## )", HELIDON_TEMPLATES.read_text(encoding="utf-8"), flags=re.MULTILINE):
        if "not in the examples" in section.split("\n", 1)[0]:
            continue
        for block in java_blocks(section):
            checked += 1
            first, _, rest = strip_lines(block).partition("\n")
            code = rest.strip() if first.startswith("//") else strip_lines(block)  # the first line names the file
            if not any(code in example for example in examples):
                drifted.append(first)
    if drifted or not checked:
        sys.exit(f"{HELIDON_TEMPLATES.relative_to(ROOT)}: {len(drifted)} of {checked} Java blocks differ from the"
                 " examples:\n  " + "\n  ".join(drifted))
    print(f"helidon templates: {checked} blocks match the examples", file=sys.stderr)


def java_file(block):
    """Returns the source path of a block, or None for a fragment."""
    package = re.search(r"^package ([\w.]+);", block, re.MULTILINE)
    if not package:
        return None
    declared = TYPE.search(block)
    name = declared.group(1) if declared else "package-info"
    test = re.search(r"(Test|IT|TestConfiguration)$", name)
    return Path("src", "test" if test else "main", "java", *package.group(1).split("."), f"{name}.java")


def snippet_files():
    """Returns {source path: source} of every Java snippet outside the templates, each in its own package."""
    text = (ROOT / "tests/skill_snippet_contexts.txt").read_text(encoding="utf-8")
    contexts = [(skill, key, source) for skill, key, source in
                re.findall(r"^=== (\S+) \| (.+)\n((?:(?!=== ).*\n)*)", text, re.MULTILINE)]
    used, files, problems = set(), {}, []
    for path in sorted(ROOT.glob("plugins/*/skills/*/SKILL.md")) + sorted(ROOT.glob("plugins/*/agents/*.md")):
        skill = path.parent.name if path.name == "SKILL.md" else path.stem
        for block in java_blocks(path.read_text(encoding="utf-8")):
            found = [i for i, (name, key, _) in enumerate(contexts) if name == skill and key in block]
            if len(found) != 1:
                problems.append(f"{len(found)} contexts for the snippet of {skill}: {block.splitlines()[0]}")
                continue
            used.add(found[0])
            imports = "".join(re.findall(r"^import .*\n", block, re.MULTILINE))
            body = re.sub(r"^import .*\n", "", block, flags=re.MULTILINE).strip()
            head, _, tail = body.partition("\n\n")
            source = contexts[found[0]][2]
            for mark, value in (("$IMPORTS", imports), ("$BODY", body), ("$HEAD", head), ("$TAIL", tail)):
                source = source.replace(mark, value)
            package = [] if source.startswith("//nopackage") else ["snippets", f"s{found[0]}"]
            public = re.search(r"^public (?:final |sealed |abstract )*(?:class|interface|record|enum) (\w+)",
                               source, re.MULTILINE)
            tree = "test" if source.startswith("//test") else "main"
            target = Path("src", tree, "java", *package, f"{public.group(1) if public else 'Snippet'}.java")
            files[target] = (f"package {'.'.join(package)};\n" if package else "") + source
    problems += [f"context without a snippet: {s} | {k}" for i, (s, k, _) in enumerate(contexts) if i not in used]
    if problems:
        sys.exit("tests/skill_snippet_contexts.txt:\n  " + "\n  ".join(problems))
    print(f"snippets: {len(files)} to compile", file=sys.stderr)
    return files


def write(project, files):
    project.mkdir(parents=True)
    for name in ("pom.xml", "lombok.config"):
        shutil.copy(EXAMPLE / name, project / name)
    for path, source in files.items():
        (project / path).parent.mkdir(parents=True, exist_ok=True)
        (project / path).write_text(source, encoding="utf-8")


def main(output):
    check_helidon()
    blocks = java_blocks(TEMPLATES.read_text(encoding="utf-8"))
    first, second = {}, {}
    for block in STUBS + blocks:
        path = java_file(block)
        if path is None:
            print(f"fragment, not compiled: {block.strip().splitlines()[0]}", file=sys.stderr)
        elif path in first:
            second[path] = block
        else:
            first[path] = block
    if len(first) <= len(STUBS):
        sys.exit(f"no Java template found in {TEMPLATES}")
    write(output / "templates", first)
    print(output / "templates")
    if second:
        write(output / "alternatives", {**first, **second})
        print(output / "alternatives")
    write(output / "snippets", snippet_files())
    print(output / "snippets")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
