#!/usr/bin/env python3
"""Checks an SVG that PlantUML (or plantroute) just drew from a diagram.

Usage: check_svg.py [--json] [--mode auto|strict|lenient] [--pitch PX] [--allow-through-packages] FILE.svg...

What it checks, per file:
  * the file is a well-formed SVG of a real diagram (not PlantUML's error picture, not empty, sized);
  * nothing is drawn outside the viewBox, no two boxes overlap;
  * every arrow joins boxes that exist;
  * arrow geometry, the rules `plantroute` guarantees: no two arrows share a piece of path, parallel arrows are
    at least `--pitch` px apart (`--pitch`/sqrt(2) for 45-degree segments, as plantroute's grid spaces them; its minimum
    pitch is 6), no arrow crosses a box, a title, a label or a
    package it does not concern, arrows cross only at right angles.

Geometry findings are errors in "strict" mode (every arrow is made of straight lines, the way plantroute writes them,
rounded corners included) and warnings in "lenient" mode (curves drawn by PlantUML itself, which promises none of these
rules). "auto" picks strict only when every
segment of every arrow is at a multiple of 45 degrees (what plantroute writes); anything else, such as PlantUML's curves
or its hand-drawn style, is lenient. Pass --mode strict for a file you know plantroute wrote. Only straight-line arrows can be checked for shared pieces
of path and parallel spacing: for curves those two checks are skipped and the report says so.

Exit code: 0 no error, 1 at least one error (a missing or unreadable file included), 2 bad command-line option.
Standard library only.
"""

import argparse
import json
import math
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

EPS = 1e-9
SAMPLES = 8  # points per curve when flattening a Bézier curve


# ------------------------------------------------------------------ geometry

class Rect:
    __slots__ = ("x1", "y1", "x2", "y2")

    def __init__(self, x1, y1, x2, y2):
        self.x1, self.y1, self.x2, self.y2 = min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2)

    def union(self, o):
        return Rect(min(self.x1, o.x1), min(self.y1, o.y1), max(self.x2, o.x2), max(self.y2, o.y2))

    def grow(self, d):
        return Rect(self.x1 - d, self.y1 - d, self.x2 + d, self.y2 + d)

    @property
    def w(self):
        return self.x2 - self.x1

    @property
    def h(self):
        return self.y2 - self.y1

    def encloses(self, o, tol=1.0):
        return self.x1 - tol <= o.x1 and self.y1 - tol <= o.y1 and o.x2 <= self.x2 + tol and o.y2 <= self.y2 + tol

    def overlap_area(self, o):
        return max(0.0, min(self.x2, o.x2) - max(self.x1, o.x1)) * max(0.0, min(self.y2, o.y2) - max(self.y1, o.y1))


def seg_hits_rect(a, b, r):
    """Does the segment a-b go through the inside of r (Liang-Barsky, strict)?"""
    dx, dy = b[0] - a[0], b[1] - a[1]
    t0, t1 = 0.0, 1.0
    for p, q in ((-dx, a[0] - r.x1), (dx, r.x2 - a[0]), (-dy, a[1] - r.y1), (dy, r.y2 - a[1])):
        if abs(p) < EPS:
            if q <= 0:
                return False
        else:
            t = q / p
            if p < 0:
                t0 = max(t0, t)
            else:
                t1 = min(t1, t)
            if t0 >= t1:
                return False
    return (t1 - t0) * math.hypot(dx, dy) > 0.5


def seg_angle(a, b):
    return math.atan2(b[1] - a[1], b[0] - a[0])


def acute_angle(s, t):
    """Acute angle in degrees between the directions of two segments."""
    d = abs(math.degrees(seg_angle(*s) - seg_angle(*t))) % 180
    return min(d, 180 - d)


def axis_aligned(s):
    """Horizontal or vertical: plantroute spaces those pitch apart, and 45-degree segments pitch/sqrt(2) apart."""
    return acute_angle(s, ((0, 0), (1, 0))) < 1.0 or acute_angle(s, ((0, 0), (0, 1))) < 1.0


def intersection(s, t):
    """Point where two non-parallel segments meet, or None."""
    (x1, y1), (x2, y2), (x3, y3), (x4, y4) = s[0], s[1], t[0], t[1]
    den = (x2 - x1) * (y4 - y3) - (y2 - y1) * (x4 - x3)
    if abs(den) < EPS:
        return None
    u = ((x3 - x1) * (y4 - y3) - (y3 - y1) * (x4 - x3)) / den
    v = ((x3 - x1) * (y2 - y1) - (y3 - y1) * (x2 - x1)) / den
    if -1e-6 <= u <= 1 + 1e-6 and -1e-6 <= v <= 1 + 1e-6:
        return (x1 + u * (x2 - x1), y1 + u * (y2 - y1))
    return None


def shared_run(s, t):
    """For two parallel segments: (distance between their lines, length they run side by side)."""
    ax, ay = s[1][0] - s[0][0], s[1][1] - s[0][1]
    n = math.hypot(ax, ay)
    if n < EPS:
        return None
    ux, uy = ax / n, ay / n
    dist = abs((t[0][0] - s[0][0]) * uy - (t[0][1] - s[0][1]) * ux)
    ts = sorted(((p[0] - s[0][0]) * ux + (p[1] - s[0][1]) * uy) for p in t)
    run = min(n, ts[1]) - max(0.0, ts[0])
    return dist, run


# ------------------------------------------------------------------ SVG reading

def local(tag):
    return tag.rsplit("}", 1)[-1]


def num(e, name, default=0.0):
    v = e.get(name)
    if v is None:
        return default
    try:
        return float(v.strip().removesuffix("px"))
    except ValueError:
        return default


def text_of(e):
    return "".join(e.itertext())


TOKEN = re.compile(r"[MmLlHhVvCcSsQqTtAaZz]|-?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")


def parse_path(d):
    """(polyline of the real curve, polyline through the corners, has a cubic or arc curve)."""
    tokens = TOKEN.findall(d)
    i, cmd = 0, None
    cur = start = (0.0, 0.0)
    broken = False
    real, corners, curved = [], [], False

    def take(n):
        """The next n numbers, or None when the path data is malformed (a command letter or the end comes first)."""
        nonlocal i, broken
        chunk = tokens[i:i + n]
        if len(chunk) < n or any(re.fullmatch(r"[A-Za-z]", x) for x in chunk):
            broken = True
            return None
        i += n
        return [float(x) for x in chunk]

    def add(p, ctrl=None):
        nonlocal cur
        if ctrl is not None:
            corners.append(ctrl)
        corners.append(p)
        real.append(p)
        cur = p

    while i < len(tokens) and not broken:
        if cmd is None and not re.fullmatch(r"[A-Za-z]", tokens[i]):
            break  # numbers before any command: not path data
        if re.fullmatch(r"[A-Za-z]", tokens[i]):
            cmd = tokens[i]
            i += 1
            if cmd in "Zz":
                add(start)
                continue
        rel = cmd.islower()
        ox, oy = cur if rel else (0.0, 0.0)
        c = cmd.upper()
        if c == "M":
            vals = take(2)
            if vals is None:
                break
            x, y = vals
            cur = start = (ox + x, oy + y)
            real.append(cur)
            corners.append(cur)
            cmd = "l" if rel else "L"
        elif c == "L":
            vals = take(2)
            if vals is None:
                break
            x, y = vals
            add((ox + x, oy + y))
        elif c == "H":
            vals = take(1)
            if vals is None:
                break
            (x,) = vals
            add((ox + x, cur[1]))
        elif c == "V":
            vals = take(1)
            if vals is None:
                break
            (y,) = vals
            add((cur[0], oy + y))
        elif c == "Q":
            vals = take(4)
            if vals is None:
                break
            x1, y1, x, y = vals
            p0, q, p1 = cur, (ox + x1, oy + y1), (ox + x, oy + y)
            for k in range(1, SAMPLES + 1):
                t = k / SAMPLES
                real.append(((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * q[0] + t * t * p1[0],
                             (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * q[1] + t * t * p1[1]))
            corners.extend([q, p1])
            cur = p1
        elif c == "C":
            vals = take(6)
            if vals is None:
                break
            x1, y1, x2, y2, x, y = vals
            p0, q1, q2, p1 = cur, (ox + x1, oy + y1), (ox + x2, oy + y2), (ox + x, oy + y)
            for k in range(1, SAMPLES + 1):
                t = k / SAMPLES
                a, b, cc, dd = (1 - t) ** 3, 3 * (1 - t) ** 2 * t, 3 * (1 - t) * t * t, t ** 3
                real.append((a * p0[0] + b * q1[0] + cc * q2[0] + dd * p1[0], a * p0[1] + b * q1[1] + cc * q2[1] + dd * p1[1]))
            corners.append(p1)
            cur = p1
            curved = True
        elif c in "ST":
            vals = take(4)
            if vals is None:
                break
            x2, y2, x, y = vals
            add((ox + x, oy + y))
            curved = True
        elif c == "A":
            vals = take(7)
            if vals is None:
                break
            add((ox + vals[5], oy + vals[6]))
            curved = True
        else:
            break
    return real, corners, curved


IDENTITY = (1.0, 0.0, 0.0, 1.0, 0.0, 0.0)
TRANSFORM = re.compile(r"(translate|rotate|scale|matrix)\s*\(([^)]*)\)")


def compose(m, n):
    """The matrix that applies n first, then m."""
    return (m[0] * n[0] + m[2] * n[1], m[1] * n[0] + m[3] * n[1],
            m[0] * n[2] + m[2] * n[3], m[1] * n[2] + m[3] * n[3],
            m[0] * n[4] + m[2] * n[5] + m[4], m[1] * n[4] + m[3] * n[5] + m[5])


def parse_transform(value):
    m = IDENTITY
    for kind, args in TRANSFORM.findall(value or ""):
        try:
            v = [float(x.removesuffix("px")) for x in re.split(r"[ ,]+", args.strip()) if x]
        except ValueError:
            continue  # unreadable arguments: leave this transform out
        if kind == "translate" and v:
            n = (1.0, 0.0, 0.0, 1.0, v[0], v[1] if len(v) > 1 else 0.0)
        elif kind == "scale" and v:
            n = (v[0], 0.0, 0.0, v[1] if len(v) > 1 else v[0], 0.0, 0.0)
        elif kind == "rotate" and v:
            a = math.radians(v[0])
            c, s_ = math.cos(a), math.sin(a)
            n = (c, s_, -s_, c, 0.0, 0.0)
            if len(v) == 3:
                n = compose(compose((1.0, 0.0, 0.0, 1.0, v[1], v[2]), n), (1.0, 0.0, 0.0, 1.0, -v[1], -v[2]))
        elif kind == "matrix" and len(v) == 6:
            n = tuple(v)
        else:
            continue
        m = compose(m, n)
    return m


def apply(m, p):
    return (m[0] * p[0] + m[2] * p[1] + m[4], m[1] * p[0] + m[3] * p[1] + m[5])


class Shape:
    """A drawn primitive, as the points of its outline (already transformed)."""

    def __init__(self, kind, pts, closed, text=""):
        self.kind, self.pts, self.closed, self.text = kind, pts, closed, text
        self.rect = Rect(min(p[0] for p in pts), min(p[1] for p in pts), max(p[0] for p in pts), max(p[1] for p in pts))

    def segments(self):
        pts = self.pts + ([self.pts[0]] if self.closed else [])
        return [(a, b) for a, b in zip(pts, pts[1:]) if math.dist(a, b) > 1e-3]


def corners_of(r):
    return [(r.x1, r.y1), (r.x2, r.y1), (r.x2, r.y2), (r.x1, r.y2)]


def font_size_from_style(e):
    found = re.search(r"font-size:\s*([\d.]+)", e.get("style") or "")
    return float(found.group(1)) if found else 13.0


def shape_of(e, m):
    """One drawn primitive as a Shape, or None when it draws nothing we can place."""
    kind = local(e.tag)
    if kind in ("rect", "image"):
        x, y = num(e, "x"), num(e, "y")
        pts, closed, text = corners_of(Rect(x, y, x + num(e, "width"), y + num(e, "height"))), True, ""
    elif kind == "text":
        text = text_of(e)
        if not text.strip():
            return None
        fs = num(e, "font-size", font_size_from_style(e))
        w = num(e, "textLength") if e.get("textLength") else len(text) * fs * 0.62
        x, y = num(e, "x"), num(e, "y")
        pts, closed = corners_of(Rect(x, y - fs * 0.85, x + w, y + fs * 0.25)), True
    elif kind == "line":
        pts, closed, text = [(num(e, "x1"), num(e, "y1")), (num(e, "x2"), num(e, "y2"))], False, ""
    elif kind in ("ellipse", "circle"):
        rx, ry = num(e, "rx", num(e, "r")), num(e, "ry", num(e, "r"))
        cx, cy = num(e, "cx"), num(e, "cy")
        pts = [(cx + rx * math.cos(2 * math.pi * k / 32), cy + ry * math.sin(2 * math.pi * k / 32)) for k in range(32)]
        closed, text = True, ""
    elif kind in ("polygon", "polyline"):
        try:
            v = [float(x) for x in re.split(r"[ ,]+", (e.get("points") or "").strip()) if x]
        except ValueError:
            return None
        pts, closed, text = list(zip(v[0::2], v[1::2])), kind == "polygon", ""
    elif kind == "path":
        pts, _, _ = parse_path(e.get("d") or "")
        closed, text = False, ""
    else:
        return None
    if not pts:
        return None
    return Shape(kind, [apply(m, p) for p in pts], closed, text)


def shapes(e, m=IDENTITY):
    m = compose(m, parse_transform(e.get("transform")))
    found = []
    s = shape_of(e, m)
    if s is not None:
        found.append(s)
    for child in e:
        found.extend(shapes(child, m))
    return found


def bbox(items):
    rects = [s.rect if isinstance(s, Shape) else s for s in items]
    if not rects:
        return None
    out = rects[0]
    for r in rects[1:]:
        out = out.union(r)
    return out


class Node:
    def __init__(self, id, name, rect, cluster, texts, outline, kind):
        self.id, self.name, self.rect, self.cluster, self.texts, self.outline, self.kind = id, name, rect, cluster, texts, outline, kind


class Link:
    def __init__(self, id, a, b, real, corners, curved, texts):
        self.id, self.a, self.b, self.real, self.corners, self.curved, self.texts = id, a, b, real, corners, curved, texts

    def points(self, straight):
        return self.corners if straight else self.real

    def segments(self, straight):
        pts = self.points(straight)
        return [(p, q) for p, q in zip(pts, pts[1:]) if math.dist(p, q) > 1e-3]


class Scene:
    def __init__(self):
        self.nodes = {}
        self.links = []
        self.free_text = []  # titles, headers, legends: never crossed
        self.shapes = []     # every shape, for the viewBox check
        self.diagram_type = None
        self.texts = []


def read_scene(root):
    sc = Scene()
    sc.diagram_type = root.get("data-diagram-type")
    groups = [c for c in root if local(c.tag) == "g" and len(c)]
    top = groups[-1] if groups else None
    if top is None:
        return sc
    sc.shapes = shapes(top)
    sc.texts = [s.text for s in sc.shapes if s.kind == "text"]
    link_els = []
    for e in top:
        cls = e.get("class", "")
        if cls == "link":
            link_els.append(e)
            continue
        sh = shapes(e)
        if not sh:
            continue
        ident = e.get("id")
        if ident and local(e.tag) == "g":
            cluster = cls == "cluster"
            words = [s for s in sh if s.kind == "text"]
            body = [s for s in sh if s.kind != "text"] if cluster else sh
            rect = bbox(body)
            texts = [s.rect for s in words]
            core_shapes = sh
            if not cluster:
                core = bbox([s for s in sh if s.kind != "text"])
                if core is not None and words and core.w <= 24 and core.h <= 24:  # port, lollipop: text hangs beside it
                    rect, texts = core, [s.rect for s in words]
                    core_shapes = [s for s in sh if s.kind != "text"]
                else:
                    texts = []
            elif words:
                sc.free_text.extend(texts)
            if rect is not None:
                outline = [sg for s in (core_shapes if not cluster else []) for sg in s.segments()]
                sc.nodes[ident] = Node(ident, e.get("data-qualified-name") or ident, rect, cluster, texts, outline, cls)
        elif any(s.kind == "text" for s in sh):
            sc.free_text.append(bbox(sh))
    for e in link_els:
        sh = shapes(e)
        paths = [n for n in e.iter() if local(n.tag) == "path"]
        path_el = next((n for n in paths if n.get("id")), paths[0] if paths else None)
        real, corners, curved = parse_path(path_el.get("d") or "") if path_el is not None else ([], [], False)
        ident = e.get("id") or (path_el.get("id") if path_el is not None else None) or f"link{len(sc.links) + 1}"
        sc.links.append(Link(ident, e.get("data-entity-1"), e.get("data-entity-2"), real, corners, curved,
                             [s.rect for s in sh if s.kind == "text"]))
    return sc


# ------------------------------------------------------------------ checks

MAX_PER_CODE = 10  # more than that would flood a reader; the rest is counted, not listed


class Report:
    def __init__(self, path):
        self.path, self.findings, self.info = path, [], []
        self.counts, self.unlisted = {}, {}

    def add(self, level, code, message):
        n = self.counts[code] = self.counts.get(code, 0) + 1
        if n > MAX_PER_CODE:
            self.unlisted[(level, code)] = self.unlisted.get((level, code), 0) + 1
            return
        self.findings.append({"level": level, "code": code, "message": message})

    def close(self):
        for (level, code), n in self.unlisted.items():
            self.findings.append({"level": level, "code": code, "message": f"{n} more of these, not listed"})
        self.unlisted = {}

    @property
    def errors(self):
        return [f for f in self.findings if f["level"] == "ERROR"]


ERROR_TEXT = re.compile(r"Syntax Error|\[From .* \(line \d+\) \]|An error has occured|Cannot find|not supported|not recognized", re.I)


def check_file(path, mode, pitch, allow_packages):
    """Never raises: a file the checker cannot handle becomes an `internal` error of that file, the others go on."""
    try:
        rep = run_checks(path, mode, pitch, allow_packages)
    except Exception as e:  # noqa: BLE001 - whatever is in the file, the batch must finish
        rep = Report(str(path))
        rep.add("ERROR", "internal", f"the checker failed on this file ({type(e).__name__}: {e}); treat the file as not verified")
    rep.close()
    return rep


def run_checks(path, mode, pitch, allow_packages):
    rep = Report(str(path))
    try:
        raw = Path(path).read_bytes()
    except OSError as e:
        rep.add("ERROR", "unreadable", f"cannot read the file: {e.strerror}")
        return rep
    if not raw.strip():
        rep.add("ERROR", "empty-file", "the file is empty")
        return rep
    if re.search(rb"<!(DOCTYPE|ENTITY)", raw):  # PlantUML never writes one; entity expansion is how XML parsers get attacked
        rep.add("ERROR", "unsafe-xml", "the file declares a DOCTYPE or an ENTITY, which PlantUML never writes: not parsed")
        return rep
    try:
        root = ET.fromstring(raw)
    except ET.ParseError as e:
        rep.add("ERROR", "not-xml", f"not well-formed XML: {e}")
        return rep
    if local(root.tag) != "svg":
        rep.add("ERROR", "not-svg", f"root element is <{local(root.tag)}>, not <svg>")
        return rep

    sc = read_scene(root)
    rep.info.append(f"diagram type: {sc.diagram_type or 'none declared'}; {len(sc.nodes)} boxes, {len(sc.links)} arrows")

    # PlantUML draws its error message as a picture, with no data-diagram-type and these texts.
    bad = [t for t in sc.texts if ERROR_TEXT.search(t)]
    if sc.diagram_type is None and bad:
        rep.add("ERROR", "plantuml-error", "this is PlantUML's error picture, not the diagram: " + " | ".join(bad[:4]))
        return rep
    if sc.diagram_type is None:
        rep.add("WARN", "no-diagram-type", "the root <svg> has no data-diagram-type: not drawn by a recent PlantUML?")
    if not sc.shapes:
        rep.add("ERROR", "empty-diagram", "nothing is drawn")
        return rep

    # size and viewBox
    w, h = num(root, "width"), num(root, "height")
    vb = [float(x) for x in re.split(r"[ ,]+", (root.get("viewBox") or "").strip()) if x]
    if len(vb) != 4 or vb[2] <= 0 or vb[3] <= 0:
        rep.add("ERROR", "no-viewbox", "the viewBox is missing or has no area")
    else:
        view = Rect(vb[0], vb[1], vb[0] + vb[2], vb[1] + vb[3])
        if w <= 0 or h <= 0:
            rep.add("ERROR", "no-size", "width or height is missing or zero")
        elif abs(w - vb[2]) > 1 or abs(h - vb[3]) > 1:
            rep.add("WARN", "size-mismatch", f"width/height {w:g}x{h:g} differ from the viewBox {vb[2]:g}x{vb[3]:g}")
        for s in sc.shapes:
            r = s.rect
            out = max(view.x1 - r.x1, view.y1 - r.y1, r.x2 - view.x2, r.y2 - view.y2)
            if s.kind == "rect" and r.w >= view.w * 0.98 and r.h >= view.h * 0.98:
                continue  # the background
            tolerance = 3.0 if s.kind == "text" else 1.5  # a text width is only estimated
            if out > tolerance:
                label = f"text {s.text!r}" if s.kind == "text" else s.kind
                rep.add("ERROR" if s.kind != "text" else "WARN", "outside-viewbox",
                        f"{label} sticks out of the viewBox by {out:.0f} px and is clipped")
                break

    if not sc.nodes:
        rep.add("WARN" if sc.diagram_type else "ERROR", "no-boxes", "no box found")
    # boxes
    # a note (internal name GMN<n>) has its callout tail in its outline, which stretches its box: not compared
    boxes = [n for n in sc.nodes.values() if n.kind == "entity" and not re.match(r"GMN\d+$", n.name) and (n.rect.w > 24 or n.rect.h > 24)]
    for i, a in enumerate(boxes):
        for b in boxes[i + 1:]:
            if a.rect.overlap_area(b.rect) > 4.0:
                rep.add("WARN", "boxes-overlap", f"boxes '{a.name}' and '{b.name}' overlap")

    if not sc.links:
        rep.info.append("no arrows: the arrow checks do not apply (sequence, activity or a diagram without relations)")
        return rep

    # arrows
    missing = {}
    for k in sc.links:
        for end in (k.a, k.b):
            if end not in sc.nodes:
                missing.setdefault(end, []).append(k.id)
        if len(k.real) < 2:
            rep.add("ERROR", "arrow-without-path", f"arrow {k.id} ({name(sc, k.a)} -> {name(sc, k.b)}) has no drawn line")

    for end, ids in missing.items():
        rep.add("WARN", "dangling-arrow", f"{len(ids)} arrow(s) ({', '.join(ids[:3])}{', ...' if len(ids) > 3 else ''}) refer to "
                                          f"{end!r}, which is not a drawn box: expected for an association-class junction, "
                                          "otherwise the SVG is damaged")

    drawn = [k for k in sc.links if len(k.real) >= 2]
    straight = mode == "strict" or (mode == "auto" and bool(drawn) and all(plantroute_like(k) for k in drawn))
    level = "ERROR" if straight else "WARN"
    curved = sum(k.curved for k in drawn)
    if not drawn:
        return rep
    rep.info.append(f"arrow geometry: {'straight lines (strict: violations are errors)' if straight else f'{curved} curved arrows (lenient: violations are warnings)'}")

    segs = {k.id: k.segments(straight) for k in drawn}
    by_id = {k.id: k for k in drawn}
    label = lambda k: f"arrow {k.id} ({name(sc, k.a)} -> {name(sc, k.b)})"

    # boxes, packages, titles and labels in the way
    for k in drawn:
        ends = {k.a, k.b}
        ends_rects = [sc.nodes[e].rect for e in ends if e in sc.nodes]
        obstacles = []
        for n in sc.nodes.values():
            if n.id in ends:
                continue
            if n.cluster:
                concerned = any(n.rect.encloses(r) for r in ends_rects)
                if not concerned and not allow_packages:
                    obstacles.append(("package", n.name, n.rect.grow(-1.0)))
            else:
                obstacles.append(("box", n.name, n.outline))
            for t in n.texts:
                obstacles.append(("caption", n.name, t))
        obstacles += [("title or free text", "", t) for t in sc.free_text]
        obstacles += [("label of another arrow", o.id, t) for o in drawn if o is not k for t in o.texts]
        for kind, who, r in obstacles:
            if isinstance(r, list):  # the outline of a box: any arrow segment that meets it goes in or out of it
                hit = next((s for s in segs[k.id] for o in r if intersection(s, o) is not None), None)
            else:
                hit = next((s for s in segs[k.id] if seg_hits_rect(*s, r)), None)
            if hit:
                what = f"{kind} '{who}'" if who else kind
                code = {"box": "through-box", "package": "through-package"}.get(kind, "through-text")
                rep.add(level, code, f"{label(k)} goes through the {what}")

    # arrows against each other
    ids = list(by_id)
    crossings, reported = 0, set()
    for i, ia in enumerate(ids):
        for ib in ids[i + 1:]:
            seen = set()
            for s in segs[ia]:
                for t in segs[ib]:
                    if acute_angle(s, t) < 1.0:
                        if not straight:
                            continue
                        run = shared_run(s, t)
                        if run is None or run[1] <= 1.0:
                            continue
                        dist, length = run
                        if dist < 0.5 and (ia, ib, "o") not in reported:
                            reported.add((ia, ib, "o"))
                            rep.add(level, "shared-path", f"{label(by_id[ia])} and {label(by_id[ib])} share {length:.0f} px of path")
                        elif 0.5 <= dist < (pitch if axis_aligned(s) else pitch / math.sqrt(2)) - 0.5 and (ia, ib, "p") not in reported:
                            reported.add((ia, ib, "p"))
                            rep.add(level, "parallel-too-close",
                                    f"{label(by_id[ia])} and {label(by_id[ib])} run side by side {dist:.1f} px apart (minimum {pitch if axis_aligned(s) else pitch / math.sqrt(2):.1f} for this direction)")
                        continue
                    p = intersection(s, t)
                    if p is None:
                        continue
                    key = (round(p[0] / 2), round(p[1] / 2))
                    if key in seen:
                        continue
                    seen.add(key)
                    crossings += 1
                    angle = acute_angle(s, t)
                    if abs(angle - 90) > 2.0 and (ia, ib, "x") not in reported:
                        reported.add((ia, ib, "x"))
                        rep.add(level, "oblique-crossing",
                                f"{label(by_id[ia])} and {label(by_id[ib])} cross at {angle:.0f}°, not 90°")
    rep.info.append(f"{crossings} crossings between arrows")
    if not straight:
        rep.info.append("not checked on curved arrows: shared pieces of path and parallel spacing")
    return rep


def plantroute_like(k):
    """Straight pieces only, every one at a multiple of 45 degrees: how plantroute draws (rounded corners aside)."""
    if k.curved:
        return False
    for s in k.segments(True):
        a = abs(math.degrees(seg_angle(*s))) % 45
        if min(a, 45 - a) > 1.0:
            return False
    return True


def name(sc, ident):
    n = sc.nodes.get(ident)
    return n.name if n else str(ident)


# ------------------------------------------------------------------ main

def main(argv):
    ap = argparse.ArgumentParser(description="Checks SVG files drawn by PlantUML or plantroute.")
    ap.add_argument("files", nargs="+", metavar="FILE.svg")
    ap.add_argument("--mode", choices=["auto", "strict", "lenient"], default="auto",
                    help="strict: arrow geometry violations are errors; lenient: warnings; auto: by the look of the arrows")
    ap.add_argument("--pitch", type=float, default=6.0, help="minimum distance between parallel arrows, px (plantroute: 6 or more)")
    ap.add_argument("--allow-through-packages", action="store_true", help="arrows may cross packages that do not concern them")
    ap.add_argument("--json", action="store_true", help="machine-readable output")
    args = ap.parse_args(argv)

    reports = [check_file(f, args.mode, args.pitch, args.allow_through_packages) for f in args.files]
    if args.json:
        print(json.dumps([{"file": r.path, "ok": not r.errors, "info": r.info, "findings": r.findings} for r in reports],
                         indent=2, ensure_ascii=False))
    else:
        for r in reports:
            errors, warns = len(r.errors), len(r.findings) - len(r.errors)
            print(f"{r.path}: {'FAIL' if errors else 'OK'} ({errors} errors, {warns} warnings)")
            for line in r.info:
                print(f"  info  {line}")
            for f in r.findings:
                print(f"  {f['level']:<5} {f['code']}: {f['message']}")
    return 1 if any(r.errors for r in reports) else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
