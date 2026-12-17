"""Tests of scripts/check_svg.py and scripts/svg_generated_hook.py. No Java, no PlantUML: the pictures are tiny SVGs
written here, shaped like PlantUML's (and plantroute's) output.

Run: python3 -m unittest discover -s plugins/mk-plantuml/tests -v
"""

import json
import os
import subprocess
import sys
import tempfile
import time
import unittest
from pathlib import Path

SCRIPTS = Path(__file__).resolve().parent.parent / "scripts"
sys.path.insert(0, str(SCRIPTS))
import check_svg  # noqa: E402


def svg(body, width=300, height=200, diagram_type='data-diagram-type="CLASS"', view=None):
    view = view or f"0 0 {width} {height}"
    return (f'<svg xmlns="http://www.w3.org/2000/svg" {diagram_type} width="{width}px" height="{height}px" '
            f'viewBox="{view}"><defs/><g font-family="sans-serif">{body}</g></svg>')


def box(ident, name, x, y, w=60, h=30, kind="entity"):
    return (f'<g class="{kind}" data-qualified-name="{name}" id="{ident}"><rect x="{x}" y="{y}" width="{w}" height="{h}" '
            f'fill="#F1F1F1" style="stroke:#181818;"/><text x="{x + 4}" y="{y + 18}" font-size="14" textLength="40">{name}</text></g>')


def link(ident, a, b, d, extra=""):
    return (f'<g class="link" data-entity-1="{a}" data-entity-2="{b}" id="{ident}"><path d="{d}" fill="none" '
            f'style="stroke:#181818;"/>{extra}</g>')


# A at the left, B at the right, on one row; C and D below them.
A = box("ent1", "A", 20, 20)
B = box("ent2", "B", 220, 20)
C = box("ent3", "C", 20, 140)
D = box("ent4", "D", 220, 140)


class CheckerTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)

    def check(self, text, mode="auto", pitch=6.0, allow_packages=False, raw=None):
        path = Path(self.tmp.name) / "diagram.svg"
        path.write_bytes(raw if raw is not None else text.encode("utf-8"))
        return check_svg.check_file(path, mode, pitch, allow_packages)

    def codes(self, report, level=None):
        return [f["code"] for f in report.findings if level in (None, f["level"])]

    # ---- the file itself

    def test_clean_routed_diagram_passes(self):
        r = self.check(svg(A + B + C + D + link("lnk1", "ent1", "ent2", "M80,35 L220,35") + link("lnk2", "ent3", "ent4", "M80,155 L220,155")))
        self.assertEqual(self.codes(r), [])

    def test_empty_truncated_and_not_svg_files(self):
        self.assertEqual(self.codes(self.check("", raw=b"")), ["empty-file"])
        self.assertEqual(self.codes(self.check(svg(A + B)[:80])), ["not-xml"])
        self.assertEqual(self.codes(self.check("<html><body/></html>")), ["not-svg"])

    def test_refuses_entity_declarations(self):
        bomb = '<!DOCTYPE svg [<!ENTITY a "aaaa">]>' + svg(A + "<text>&a;</text>")
        self.assertEqual(self.codes(self.check(bomb)), ["unsafe-xml"])

    def test_plantuml_error_picture(self):
        text = svg('<text x="0" y="20" font-size="14">[From bad.puml (line 3) ]</text><text x="0" y="40" font-size="14">'
                   'Syntax Error? (Assumed diagram type: class)</text>', diagram_type="")
        r = self.check(text)
        self.assertEqual(self.codes(r, "ERROR"), ["plantuml-error"])
        self.assertIn("line 3", r.findings[0]["message"])

    def test_a_class_named_error_is_not_the_error_picture(self):
        r = self.check(svg(box("ent1", "SyntaxErrorHandler", 20, 20, 120)))
        self.assertEqual(self.codes(r), [])

    def test_nothing_drawn(self):
        self.assertEqual(self.codes(self.check(svg("")), "ERROR"), ["empty-diagram"])

    def test_clipped_by_the_viewbox(self):
        r = self.check(svg(A + B, view="0 0 150 200"))
        self.assertIn("outside-viewbox", self.codes(r, "ERROR"))

    def test_missing_viewbox(self):
        text = svg(A).replace(' viewBox="0 0 300 200"', "")
        self.assertIn("no-viewbox", self.codes(self.check(text), "ERROR"))

    def test_sequence_diagram_without_arrows_is_not_judged_on_arrows(self):
        body = box("ent1", "Alice", 10, 10, 50, 20, "participant") + box("msg1", "m", 20, 15, 60, 10, "message")
        r = self.check(svg(body, diagram_type='data-diagram-type="SEQUENCE"'))
        self.assertEqual(self.codes(r), [])
        self.assertTrue(any("no arrows" in line for line in r.info))

    def test_arrow_to_an_unknown_box_is_a_warning(self):
        r = self.check(svg(A + B + link("lnk1", "ent1", "ent9", "M80,35 L220,35")))
        self.assertEqual(self.codes(r, "WARN"), ["dangling-arrow"])

    # ---- arrows against each other

    def test_two_arrows_sharing_a_piece_of_path(self):
        r = self.check(svg(A + B + link("lnk1", "ent1", "ent2", "M80,35 L220,35") + link("lnk2", "ent1", "ent2", "M100,35 L200,35")))
        self.assertIn("shared-path", self.codes(r, "ERROR"))

    def test_parallel_arrows_too_close_then_far_enough(self):
        near = svg(A + B + link("lnk1", "ent1", "ent2", "M80,30 L220,30") + link("lnk2", "ent1", "ent2", "M80,33 L220,33"))
        self.assertIn("parallel-too-close", self.codes(self.check(near), "ERROR"))
        far = svg(A + B + link("lnk1", "ent1", "ent2", "M80,30 L220,30") + link("lnk2", "ent1", "ent2", "M80,40 L220,40"))
        self.assertEqual(self.codes(self.check(far)), [])
        self.assertIn("parallel-too-close", self.codes(self.check(far, pitch=12.0), "ERROR"))

    def test_right_angle_crossing_is_allowed_and_oblique_is_not(self):
        right = svg(A + B + C + D + link("lnk1", "ent1", "ent2", "M80,100 L220,100") + link("lnk2", "ent1", "ent3", "M150,60 L150,160"))
        r = self.check(right)
        self.assertEqual(self.codes(r), [])
        self.assertIn("1 crossings between arrows", r.info)
        oblique = svg(A + B + C + D + link("lnk1", "ent1", "ent2", "M80,100 L220,100") + link("lnk2", "ent1", "ent3", "M120,60 L180,140"))
        self.assertIn("oblique-crossing", self.codes(self.check(oblique), "ERROR"))

    def test_rounded_corners_do_not_count_as_oblique_segments(self):
        d1 = "M80,35 L140,35 Q150,35 150,45 L150,100"
        d2 = "M20,80 L260,80"
        r = self.check(svg(A + B + C + D + link("lnk1", "ent1", "ent2", d1) + link("lnk2", "ent3", "ent4", d2)))
        self.assertEqual(self.codes(r), [])

    # ---- arrows against boxes, packages and text

    def test_arrow_through_a_box(self):
        middle = box("ent5", "M", 120, 20)
        r = self.check(svg(A + B + middle + link("lnk1", "ent1", "ent2", "M80,35 L220,35")))
        self.assertEqual(self.codes(r, "ERROR"), ["through-box"])
        self.assertIn("'M'", r.findings[0]["message"])

    def test_arrow_beside_the_bounding_box_of_an_ellipse_is_fine(self):
        ellipse = ('<g class="entity" data-qualified-name="U" id="ent5"><ellipse cx="150" cy="35" rx="40" ry="20" '
                   'fill="#F1F1F1" style="stroke:#181818;"/></g>')
        # goes round the top-left corner of the ellipse's bounding box (110..190 x 15..55) without touching the ellipse
        corner = svg(A + B + ellipse + link("lnk1", "ent1", "ent2", "M80,22 L114,22 L114,5 L230,5"))
        self.assertEqual(self.codes(self.check(corner)), [])
        through = svg(A + B + ellipse + link("lnk1", "ent1", "ent2", "M80,35 L220,35"))
        self.assertEqual(self.codes(self.check(through), "ERROR"), ["through-box"])

    def package(self):
        return (f'<g class="cluster" data-qualified-name="P" id="ent6"><rect x="100" y="80" width="100" height="100" fill="none" '
                f'style="stroke:#181818;"/><text x="110" y="95" font-size="14" textLength="10">P</text></g>')

    def test_arrow_through_a_package_that_does_not_concern_it(self):
        text = svg(A + B + C + D + self.package() + link("lnk1", "ent1", "ent2", "M80,35 L220,35") + link("lnk2", "ent3", "ent4", "M80,155 L220,155"))
        r = self.check(text)
        self.assertEqual(self.codes(r, "ERROR"), ["through-package"])
        self.assertEqual(self.codes(self.check(text, allow_packages=True)), [])

    def test_arrow_into_a_package_that_holds_one_end(self):
        inside = box("ent7", "X", 120, 120)
        text = svg(A + inside + self.package() + link("lnk1", "ent1", "ent7", "M50,50 L50,135 L120,135"))
        self.assertEqual(self.codes(self.check(text)), [])

    def test_arrow_through_a_title(self):
        title = '<text x="100" y="40" fill="#000" font-size="14" textLength="80">A title</text>'
        r = self.check(svg(A + B + title + link("lnk1", "ent1", "ent2", "M80,35 L220,35")))
        self.assertEqual(self.codes(r, "ERROR"), ["through-text"])

    def test_label_moved_by_a_transform_is_where_the_transform_puts_it(self):
        label = '<text x="0" y="0" font-size="12" textLength="40"{t}>uses</text>'
        elsewhere = svg(A + B + C + D + link("lnk1", "ent1", "ent2", "M80,35 L220,35") +
                        link("lnk2", "ent3", "ent4", "M80,155 L220,155", label.format(t=' transform="translate(120,100)"')))
        self.assertEqual(self.codes(self.check(elsewhere)), [])
        on_the_arrow = svg(A + B + C + D + link("lnk1", "ent1", "ent2", "M80,35 L220,35") +
                           link("lnk2", "ent3", "ent4", "M80,155 L220,155", label.format(t=' transform="translate(120,38)"')))
        self.assertEqual(self.codes(self.check(on_the_arrow), "ERROR"), ["through-text"])

    # ---- curves, as PlantUML draws them

    def test_curved_arrows_give_warnings_not_errors(self):
        oblique = svg(A + B + C + D + link("lnk1", "ent1", "ent2", "M80,35 C120,35 180,35 220,35") +
                      link("lnk2", "ent3", "ent2", "M80,155 C100,110 130,60 200,10"))
        r = self.check(oblique)
        self.assertEqual(self.codes(r, "ERROR"), [])
        self.assertIn("oblique-crossing", self.codes(r, "WARN"))
        self.assertTrue(any("not checked on curved arrows" in line for line in r.info))
        self.assertIn("oblique-crossing", self.codes(self.check(oblique, mode="strict"), "ERROR"))


class HookTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.dir = Path(self.tmp.name)

    def run_hook(self, command, tool_name="Bash", response=None):
        event = {"hook_event_name": "PostToolUse", "tool_name": tool_name, "cwd": str(self.dir),
                 "tool_input": {"command": command}, "tool_response": response or {"stdout": "", "stderr": ""}}
        done = subprocess.run([sys.executable, str(SCRIPTS / "svg_generated_hook.py")], input=json.dumps(event),
                              capture_output=True, text=True, env={**os.environ, "CLAUDE_PLUGIN_ROOT": str(SCRIPTS.parent)})
        self.assertEqual(done.returncode, 0, done.stderr)
        return json.loads(done.stdout)["hookSpecificOutput"]["additionalContext"] if done.stdout.strip() else None

    def test_ignores_other_commands(self):
        for command in ("ls -la", "git status", "plantuml -tpng a.puml", "cat plantuml-notes.md", "java -jar plantuml.jar a.puml"):
            self.assertIsNone(self.run_hook(command), command)
        self.assertIsNone(self.run_hook("plantuml -tsvg a.puml", tool_name="Write"))

    def test_survives_garbage_on_stdin(self):
        done = subprocess.run([sys.executable, str(SCRIPTS / "svg_generated_hook.py")], input="{not json", capture_output=True, text=True)
        self.assertEqual((done.returncode, done.stdout), (0, ""))

    def test_plantuml_svg_names_the_fresh_files_and_the_agent(self):
        (self.dir / "a.puml").write_text("@startuml\nA -> B\n@enduml\n")
        (self.dir / "a.svg").write_text("<svg/>")
        old = self.dir / "old.svg"
        old.write_text("<svg/>")
        os.utime(old, (time.time() - 3600, time.time() - 3600))
        for command in ("plantuml -tsvg a.puml", "java -jar plantuml.jar --svg a.puml", "plantuml --format svg a.puml", "plantuml -f svg a.puml"):
            text = self.run_hook(command)
            self.assertIsNotNone(text, command)
            self.assertIn(str(self.dir.resolve() / "a.svg"), text)
            self.assertNotIn("old.svg", text)
            self.assertIn("mk-plantuml:plantuml-svg-checker", text)
            self.assertIn("check_svg.py", text)

    def test_plantroute_output_is_read_from_what_it_prints(self):
        out = self.dir / "build"
        out.mkdir()
        routed = out / "arch.routed.svg"
        routed.write_text("<svg/>")
        os.utime(routed, (time.time() - 3600, time.time() - 3600))  # stale on purpose: found through the printed path
        text = self.run_hook("plantroute -o build arch.puml", response={"stdout": "arch : 5 flèches\n  -> build/arch.routed.svg\n", "stderr": ""})
        self.assertIn(str(routed.resolve()), text)

    def test_options_of_the_command_are_passed_on_to_the_checker(self):
        (self.dir / "a.svg").write_text("<svg/>")
        text = self.run_hook("plantroute --pitch 14 --through-packages a.puml", response={"stdout": "-> a.routed.svg", "stderr": ""})
        self.assertIn("--allow-through-packages", text)
        self.assertIn("--pitch 14", text)

    def test_no_file_found_still_names_the_agent(self):
        text = self.run_hook("cat a.puml | plantuml -tsvg -pipe")
        self.assertIn("No SVG file could be located", text)
        self.assertIn("mk-plantuml:plantuml-svg-checker", text)

    def test_hooks_json_runs_this_script_after_bash(self):
        hooks = json.loads((SCRIPTS.parent / "hooks" / "hooks.json").read_text(encoding="utf-8"))
        group = hooks["hooks"]["PostToolUse"][0]
        self.assertEqual(group["matcher"], "Bash")
        handler = group["hooks"][0]
        self.assertEqual(handler["type"], "command")
        self.assertIn("scripts/svg_generated_hook.py", " ".join(handler["args"]))
        self.assertTrue((SCRIPTS / "svg_generated_hook.py").is_file())


if __name__ == "__main__":
    unittest.main()
