//! What PlantUML drew: boxes, packages, texts and arrows, read from its SVG; and how the new arrows are written back.
//!
//! The SVG is edited as text, at exact byte positions, so everything but the arrows stays byte for byte identical.

use crate::geom::*;
use crate::{Config, Failure};
use regex::Regex;
use roxmltree::Node as Xml;
use std::collections::{BTreeMap, HashMap};
use std::ops::Range;
use std::sync::LazyLock;

/// The 8 grid directions, clockwise from "right" (y grows downwards).
pub const DX: [f64; 8] = [1.0, 1.0, 0.0, -1.0, -1.0, -1.0, 0.0, 1.0];
pub const DY: [f64; 8] = [0.0, 1.0, 1.0, 1.0, 0.0, -1.0, -1.0, -1.0];

/// Where an arrow may touch a box: one grid line on one side (0 right, 1 bottom, 2 left, 3 top).
#[derive(Clone, Copy, Debug)]
pub struct Port {
    pub node: usize,
    pub side: usize,
    pub line: usize,
    pub slot: usize,
    /// On the real outline.
    pub tip: Pt,
    /// On the bounding box.
    pub edge: Pt,
    /// Distance from the middle of the side.
    pub off: f64,
}

pub struct Node {
    pub id: String,
    pub name: String,
    pub rect: Rect,
    pub outline: Vec<Seg>,
    pub cluster: bool,
    /// Invisible junction of an association class.
    pub point: bool,
    /// Text hanging beside a tiny symbol (port, lollipop): arrows aim at the symbol, never at the text.
    pub caption: Vec<Rect>,
    pub ports: [Vec<Option<Port>>; 4],
}

/// Arrow head or tail, moved and rotated as a rigid block.
#[derive(Default, Clone)]
pub struct Glyph {
    pub els: Vec<usize>,
    pub tip: Option<Pt>,
    pub angle: f64,
    pub depth: f64,
    pub half: f64,
    /// Distance between the tip and the point where the line must stop.
    pub gap: f64,
}

#[derive(Clone, Copy, Debug)]
pub struct Spot {
    pub rect: Rect,
    pub dir: f64,
    pub cost: f64,
}

#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Place {
    Middle,
    Start,
    End,
}

pub struct Label {
    pub els: Vec<usize>,
    /// Small triangles of `label >`, with their centre.
    pub pointers: Vec<(usize, Pt)>,
    pub rect: Rect,
    pub place: Place,
    /// Direction of the original line next to it.
    pub dir: f64,
    pub placed: Option<Spot>,
}

#[derive(Clone, Debug)]
pub struct Route {
    pub pa: Port,
    pub pb: Port,
    /// Tip to tip, corners only.
    pub pts: Vec<Pt>,
    /// Grid vertices and how each is used: axis 0..=3 when passing straight, 4 when exclusive.
    pub cells: Vec<(usize, u8)>,
    pub slots: Vec<usize>,
    pub diag: Vec<(usize, usize)>,
    pub len: f64,
    pub bends: usize,
}

impl Route {
    pub fn segs(&self) -> Vec<Seg> {
        polyline(&self.pts, false)
    }
}

pub enum Line {
    /// Byte range of the `d` attribute value.
    Existing(Range<usize>),
    /// Link PlantUML did not declare (note spikes).
    New { id: String },
}

pub struct Link {
    pub a: usize,
    pub b: usize,
    pub name: String,
    pub line: Line,
    pub ga: Glyph,
    pub gb: Glyph,
    pub labels: Vec<Label>,
    pub forbidden: Vec<bool>,
    pub route: Option<Route>,
    pub solo: f64,
}

pub struct Scene {
    pub svg: String,
    pub nodes: Vec<Node>,
    pub links: Vec<Link>,
    /// Titles and other free text: never crossed.
    pub texts: Vec<Rect>,
    /// Package borders: crossed, never followed.
    pub frames: Vec<Seg>,
    pub warnings: Vec<String>,
    edits: Vec<(Range<usize>, String)>,
    body_end: usize,
}

// ---------------------------------------------------------------- reading

struct Shape {
    /// Byte offset right after the tag name: that is where a transform goes.
    at: usize,
    kind: String,
    segs: Vec<Seg>,
    id: bool,
    d: Option<(String, Range<usize>)>,
}

impl Shape {
    fn is_text(&self) -> bool {
        self.kind == "text"
    }
}

fn num(e: Xml, a: &str) -> f64 {
    e.attribute(a).and_then(|s| s.trim_end_matches("px").parse().ok()).unwrap_or(0.0)
}

fn text_of(e: Xml) -> String {
    e.descendants().filter(|n| n.is_text()).filter_map(|n| n.text()).collect()
}

/// Outline of one SVG primitive; `None` when the element draws nothing.
fn shape(e: Xml) -> Option<Shape> {
    let kind = e.tag_name().name();
    let segs = match kind {
        "rect" | "image" => {
            let (x, y) = (num(e, "x"), num(e, "y"));
            rect(x, y, x + num(e, "width"), y + num(e, "height")).sides().to_vec()
        }
        "text" => {
            let t = text_of(e);
            if t.trim().is_empty() {
                return None;
            }
            let fs = if e.has_attribute("font-size") { num(e, "font-size") } else { 13.0 };
            let w = if e.has_attribute("textLength") { num(e, "textLength") } else { t.chars().count() as f64 * fs * 0.62 };
            let (x, y) = (num(e, "x"), num(e, "y"));
            rect(x, y - fs * 0.85, x + w, y + fs * 0.25).sides().to_vec()
        }
        "line" => vec![seg(pt(num(e, "x1"), num(e, "y1")), pt(num(e, "x2"), num(e, "y2")))],
        "ellipse" => ellipse(pt(num(e, "cx"), num(e, "cy")), num(e, "rx"), num(e, "ry")),
        "circle" => ellipse(pt(num(e, "cx"), num(e, "cy")), num(e, "r"), num(e, "r")),
        "polygon" | "polyline" => {
            let v: Vec<f64> = e
                .attribute("points")?
                .split([' ', ','])
                .filter_map(|s| s.parse().ok())
                .collect();
            let p: Vec<Pt> = v.chunks_exact(2).map(|c| pt(c[0], c[1])).collect();
            polyline(&p, kind == "polygon")
        }
        "path" => flatten(e.attribute("d")?),
        _ => return None,
    };
    if segs.is_empty() {
        return None;
    }
    Some(Shape {
        at: e.range().start + 1 + e.tag_name().name().len(),
        kind: kind.to_string(),
        segs,
        id: e.has_attribute("id"),
        d: e.attribute_node("d").map(|a| (a.value().to_string(), a.range_value())),
    })
}

fn shapes(e: Xml) -> Vec<Shape> {
    e.descendants().filter(|n| n.is_element()).filter_map(shape).collect()
}

/// The arrow's own line: PlantUML gives it an id with Graphviz, and draws it first with Smetana.
fn main_path(sh: &[Shape]) -> Option<usize> {
    let path = |s: &Shape| s.kind == "path";
    sh.iter().position(|s| path(s) && s.id).or_else(|| sh.iter().position(path))
}

struct Bubble {
    note: usize,
    tip: Pt,
    foot: Pt,
}

impl Scene {
    pub fn read(src: &str, svg: String) -> Result<Scene, Failure> {
        let text = svg.clone();
        let doc = roxmltree::Document::parse(&text).map_err(|e| Failure::Fatal(format!("SVG de PlantUML illisible : {e}")))?;
        let top = doc
            .root_element()
            .children()
            .rfind(|n| n.tag_name().name() == "g")
            .ok_or_else(|| Failure::Fatal("SVG de PlantUML inattendu (aucun groupe)".into()))?;
        let body_end = text[..top.range().end].rfind("</").unwrap_or(top.range().end);
        let mut sc = Scene { svg, nodes: vec![], links: vec![], texts: vec![], frames: vec![], warnings: vec![], edits: vec![], body_end };
        let mut by_id: HashMap<String, usize> = HashMap::new();
        let mut link_els = vec![];
        let mut bubbles = vec![];
        let mut dots: Vec<(Range<usize>, Rect)> = vec![]; // junctions drawn by PlantUML itself

        for e in top.children().filter(|n| n.is_element()) {
            let class = e.attribute("class").unwrap_or("");
            if class == "link" {
                link_els.push(e);
                continue;
            }
            let mut sh = shapes(e);
            let Some(all) = sh.iter().filter_map(|s| bbox(&s.segs)).reduce(|a, b| a.union(b)) else { continue };
            let Some(id) = e.attribute("id").filter(|_| e.tag_name().name() == "g") else {
                if e.tag_name().name() == "ellipse" && all.w() < 8.0 {
                    dots.push((e.range(), all));
                } else {
                    sc.texts.push(all);
                }
                continue;
            };
            let n = sc.nodes.len();
            let cluster = class == "cluster";
            let mut caption = vec![];
            let mut outline: Vec<Seg> = vec![];
            if cluster {
                sc.texts.extend(sh.iter().filter(|s| s.is_text()).filter_map(|s| bbox(&s.segs)));
                outline.extend(sh.iter().filter(|s| !s.is_text()).flat_map(|s| s.segs.iter()));
                sc.frames.extend(&outline);
            } else {
                if let Some((tip, foot)) = sc.cut_spike(&mut sh) {
                    bubbles.push(Bubble { note: n, tip, foot });
                }
                outline.extend(sh.iter().flat_map(|s| s.segs.iter()));
            }
            let Some(r) = bbox(&outline) else { continue };
            if !cluster {
                let core: Vec<Seg> = sh.iter().filter(|s| !s.is_text()).flat_map(|s| s.segs.iter().copied()).collect();
                let words: Vec<Rect> = sh.iter().filter(|s| s.is_text()).filter_map(|s| bbox(&s.segs)).collect();
                if let Some(c) = bbox(&core) {
                    if !words.is_empty() && c.w() <= 24.0 && c.h() <= 24.0 {
                        outline = core;
                        caption = words;
                    }
                }
            }
            sc.nodes.push(Node {
                id: id.to_string(),
                name: e.attribute("data-qualified-name").unwrap_or(id).to_string(),
                rect: r,
                outline,
                cluster,
                point: false,
                caption,
                ports: Default::default(),
            });
            by_id.insert(id.to_string(), n);
        }

        sc.junctions(&link_els, &mut by_id, &mut dots);
        sc.texts.extend(dots.into_iter().map(|d| d.1));
        let lines: Vec<&str> = src.lines().collect();
        for g in &link_els {
            sc.read_link(*g, &by_id, &lines)?;
        }
        sc.spikes_to_links(bubbles);
        if sc.links.is_empty() {
            static ELK: LazyLock<Regex> = LazyLock::new(|| Regex::new(r"(?m)^\s*!pragma\s+layout\s+elk\b").unwrap());
            if ELK.is_match(src) {
                return Err(Failure::Fatal(
                    "avec ELK, PlantUML n'indique pas quelles boîtes relie chaque flèche. Relancez avec --engine dot".into(),
                ));
            }
            return Err(Failure::Fatal(
                "aucune flèche reconnue. Seuls les diagrammes à graphe sont gérés (classes, composants, déploiement, \
                 cas d'utilisation, états, objets), pas les séquences ni les activités"
                    .into(),
            ));
        }
        Ok(sc)
    }

    /// Notes are drawn as speech bubbles whose spike ignores everything in its way.
    /// Cuts the spike off; a routed dashed line replaces it.
    fn cut_spike(&mut self, sh: &mut [Shape]) -> Option<(Pt, Pt)> {
        static VERTEX: LazyLock<Regex> = LazyLock::new(|| Regex::new(r"[ML](-?[\d.]+),(-?[\d.]+) ?").unwrap());
        let first = sh.first_mut()?;
        let (d, range) = first.d.clone()?;
        if d.contains(['C', 'Q']) {
            return None;
        }
        let v: Vec<(Pt, Range<usize>)> = VERTEX
            .captures_iter(&d)
            .map(|c| Some((pt(c[1].parse().ok()?, c[2].parse().ok()?), c.get(0)?.range())))
            .collect::<Option<_>>()?;
        let w = v.windows(3).find(|w| {
            let (a, t, b) = (w[0].0, w[1].0, w[2].0);
            let base = |p: f64, q: f64| ((p - q).abs() - 8.0).abs() < 0.1;
            (a.x - b.x).abs() < 0.01 && base(a.y, b.y) && (t.x - a.x).abs() > 1.0
                || (a.y - b.y).abs() < 0.01 && base(a.x, b.x) && (t.y - a.y).abs() > 1.0
        })?;
        let (tip, cut) = (w[1].0, w[1].1.clone());
        let foot = pt((w[0].0.x + w[2].0.x) / 2.0, (w[0].0.y + w[2].0.y) / 2.0);
        let clean = format!("{}{}", &d[..cut.start], &d[cut.end..]);
        first.segs = flatten(&clean);
        self.edits.push((range, clean));
        Some((tip, foot))
    }

    fn spikes_to_links(&mut self, bubbles: Vec<Bubble>) {
        for b in bubbles {
            let dist = |n: &Node| {
                if n.cluster {
                    n.outline.iter().map(|s| s.dist(b.tip)).fold(f64::MAX, f64::min) + 4.0
                } else {
                    n.rect.dist(b.tip)
                }
            };
            let best = (0..self.nodes.len())
                .filter(|&i| i != b.note)
                .map(|i| (dist(&self.nodes[i]), i))
                .filter(|x| x.0 < 12.0)
                .min_by(|x, y| x.0.total_cmp(&y.0));
            let Some((_, target)) = best else {
                self.warnings.push(format!("note sans cible retrouvée : {}", self.nodes[b.note].name));
                continue;
            };
            let name = format!("{} -> {}", self.nodes[b.note].name, self.nodes[target].name);
            let a = seg(b.foot, b.tip).angle();
            self.links.push(Link {
                a: b.note,
                b: target,
                line: Line::New { id: format!("{}-to-{}", self.nodes[b.note].id, self.nodes[target].id) },
                name,
                ga: Glyph { angle: a + std::f64::consts::PI, tip: Some(b.foot), ..Default::default() },
                gb: Glyph { angle: a, tip: Some(b.tip), ..Default::default() },
                labels: vec![],
                forbidden: vec![],
                route: None,
                solo: 0.0,
            });
        }
    }

    /// Association classes hang on a point that PlantUML references without declaring it.
    fn junctions(&mut self, link_els: &[Xml], by_id: &mut HashMap<String, usize>, dots: &mut Vec<(Range<usize>, Rect)>) {
        let mut loose: BTreeMap<String, Vec<Pt>> = BTreeMap::new();
        for g in link_els {
            for (attr, first) in [("data-entity-1", true), ("data-entity-2", false)] {
                let Some(id) = g.attribute(attr).filter(|id| !by_id.contains_key(*id)) else { continue };
                let sh = shapes(*g);
                if let Some(p) = main_path(&sh).map(|i| &sh[i]) {
                    let end = if first { p.segs[0].a } else { p.segs[p.segs.len() - 1].b };
                    loose.entry(id.to_string()).or_default().push(end);
                }
            }
        }
        for (id, l) in loose {
            let k = l.len() as f64;
            let c = pt(l.iter().map(|p| p.x).sum::<f64>() / k, l.iter().map(|p| p.y).sum::<f64>() / k);
            if !(2..=4).contains(&l.len()) || l.iter().any(|p| p.dist(c) > 12.0) {
                continue;
            }
            let r = rect(c.x, c.y, c.x, c.y).grow(3.0);
            by_id.insert(id.clone(), self.nodes.len());
            self.nodes.push(Node {
                id,
                name: "jonction".into(),
                rect: r,
                outline: vec![],
                cluster: false,
                point: true,
                caption: vec![],
                ports: Default::default(),
            });
            dots.retain(|d| {
                let same = d.1.hits(&r.grow(4.0));
                if same {
                    self.edits.push((d.0.clone(), String::new()));
                }
                !same
            });
        }
    }

    fn read_link(&mut self, g: Xml, by_id: &HashMap<String, usize>, lines: &[&str]) -> Result<(), Failure> {
        let end = |a: &str| g.attribute(a).and_then(|id| by_id.get(id)).copied();
        let (a, b) = (end("data-entity-1"), end("data-entity-2"));
        let label_of = |i: Option<usize>| i.map_or("?", |i| self.nodes[i].name.as_str()).to_string();
        let name = format!("{} -> {}", label_of(a), label_of(b));
        let src_line = g.attribute("data-source-line").and_then(|s| s.parse::<usize>().ok());
        let (Some(a), Some(b)) = (a, b) else {
            let at = src_line.map_or("?".into(), |l| (l + 1).to_string());
            return Err(Failure::Fatal(format!("flèche sans boîte identifiable, ligne {at} ({name})")));
        };
        let sh = shapes(g);
        let Some(p) = main_path(&sh) else {
            return Err(Failure::Fatal(format!("flèche sans tracé : {name}")));
        };
        let mut line = sh[p].segs.clone();
        line.retain(|s| s.len() > 1e-3);
        let (Some(first), Some(last)) = (line.first(), line.last()) else {
            return Err(Failure::Fatal(format!("flèche de longueur nulle : {name}")));
        };
        let (s, e) = (first.a, last.b);

        let (mut heads, mut texts, mut deco) = ([vec![], vec![]], vec![], vec![]);
        for (i, x) in sh.iter().enumerate().filter(|(i, _)| *i != p) {
            if x.is_text() {
                texts.push(i);
                continue;
            }
            let near = |q: Pt| x.segs.iter().map(|z| z.dist(q)).fold(f64::MAX, f64::min);
            let (da, db) = (near(s), near(e));
            if da.min(db) > 12.0 {
                deco.push(i);
            } else {
                heads[usize::from(db < da)].push(i);
            }
        }
        let ga = glyph(&sh, &heads[0], s, dir_out(&line, true));
        let gb = glyph(&sh, &heads[1], e, dir_out(&line, false));

        let code = src_line.and_then(|l| lines.get(l)).copied().unwrap_or("");
        static MEMBER: LazyLock<Regex> = LazyLock::new(|| Regex::new(r"\w::\w").unwrap());
        if MEMBER.is_match(code) {
            let l = src_line.unwrap_or(0) + 1;
            self.warnings.push(format!("ligne {l} : ancrage sur un membre (::) non conservé, la flèche vise la boîte entière"));
        }

        // PlantUML writes the middle label first, then the cardinalities
        let q = cardinalities(code).min(texts.len());
        let quants = texts.split_off(texts.len() - q);
        let mut labels = vec![];
        if !texts.is_empty() || !deco.is_empty() {
            let all: Vec<usize> = texts.iter().chain(&deco).copied().collect();
            let mut l = label(&sh, &all, Place::Middle);
            let c = l.rect.center();
            l.dir = line.iter().min_by(|x, y| x.dist(c).total_cmp(&y.dist(c))).map_or(0.0, Seg::angle);
            // only the triangle turns with the arrow; a note on the link moves as a block
            let small = |i: &&usize| sh[**i].kind == "polygon" && bbox(&sh[**i].segs).is_some_and(|b| b.w().max(b.h()) < 14.0);
            l.pointers = deco.iter().filter(small).filter_map(|&i| Some((sh[i].at, bbox(&sh[i].segs)?.center()))).collect();
            l.els.retain(|at| !l.pointers.iter().any(|x| x.0 == *at));
            if q == 0 && self.nodes[a].point != self.nodes[b].point {
                l.place = if self.nodes[a].point { Place::End } else { Place::Start }; // cardinality of an association class
            }
            labels.push(l);
        }
        let mut ql: Vec<Label> = quants.iter().map(|&i| label(&sh, &[i], Place::Start)).collect();
        match &mut ql[..] {
            [x] if x.rect.dist(e) < x.rect.dist(s) => x.place = Place::End,
            [x, y] => {
                let swap = x.rect.dist(s) + y.rect.dist(e) > x.rect.dist(e) + y.rect.dist(s) + EPS;
                if swap { x.place = Place::End } else { y.place = Place::End }
            }
            _ => {}
        }
        labels.extend(ql);
        let d = sh[p].d.as_ref().expect("a path has data").1.clone();
        self.links.push(Link { a, b, name, line: Line::Existing(d), ga, gb, labels, forbidden: vec![], route: None, solo: 0.0 });
        Ok(())
    }

    // ------------------------------------------------------------ writing

    pub fn out_dir(&self, k: usize, first: bool) -> usize {
        let r = self.links[k].route.as_ref().expect("routed");
        let side = if first { r.pa.side } else { r.pb.side };
        (side * 2 + if self.inward(k, first) { 4 } else { 0 }) % 8
    }

    /// Is this end attached to the inside of a package that holds the other end?
    pub fn inward(&self, k: usize, first: bool) -> bool {
        let l = &self.links[k];
        let (me, other) = if first { (l.a, l.b) } else { (l.b, l.a) };
        me != other && self.nodes[me].cluster && self.nodes[me].rect.encloses(&self.nodes[other].rect)
    }

    /// The final SVG, once every link has a route and every label a spot.
    pub fn write(&self) -> String {
        let mut edits = self.edits.clone();
        let mut extra = String::new();
        let mut all = self.nodes.iter().map(|n| n.rect).chain(self.texts.iter().copied()).reduce(|a, b| a.union(b));
        let mut grow = |r: Rect| all = Some(all.map_or(r, |a| a.union(r)));
        for n in self.nodes.iter().filter(|n| n.point) {
            let c = n.rect.center();
            extra += &format!(r##"<ellipse cx="{}" cy="{}" rx="3" ry="3" fill="#181818"/>"##, f(c.x), f(c.y));
        }
        for (i, k) in self.links.iter().enumerate() {
            let r = k.route.as_ref().expect("routed");
            let (oa, ob) = (self.out_dir(i, true), self.out_dir(i, false));
            let d = path_data(r, oa, k.ga.gap, ob, k.gb.gap);
            match &k.line {
                Line::Existing(at) => edits.push((at.clone(), d)),
                Line::New { id } => {
                    extra += &format!(
                        r##"<g class="link" data-entity-1="{}" data-entity-2="{}"><path id="{id}" d="{d}" fill="none" style="stroke:#181818;stroke-width:0.8;stroke-dasharray:4,4;"/></g>"##,
                        self.nodes[k.a].id, self.nodes[k.b].id
                    )
                }
            }
            for (g, p, o) in [(&k.ga, &r.pa, oa), (&k.gb, &r.pb, ob)] {
                let Some(tip) = g.tip else { continue };
                let rot = (-DY[o]).atan2(-DX[o]) - g.angle;
                let t = format!(
                    r#" transform="translate({},{}) rotate({}) translate({},{})""#,
                    f(p.tip.x), f(p.tip.y), f(rot.to_degrees()), f(-tip.x), f(-tip.y)
                );
                edits.extend(g.els.iter().map(|&at| (at..at, t.clone())));
            }
            for l in &k.labels {
                let s = l.placed.expect("placed");
                let t = format!("translate({},{})", f(s.rect.x1 - l.rect.x1), f(s.rect.y1 - l.rect.y1));
                edits.extend(l.els.iter().map(|&at| (at..at, format!(r#" transform="{t}""#))));
                for (at, c) in &l.pointers {
                    // keep the triangle pointing along the new line
                    let turn = f((s.dir - l.dir).to_degrees());
                    edits.push((*at..*at, format!(r#" transform="{t} rotate({turn},{},{})""#, f(c.x), f(c.y))));
                }
                grow(s.rect);
            }
            r.segs().iter().for_each(|s| grow(s.bbox()));
        }
        edits.push((self.body_end..self.body_end, extra));
        edits.sort_by_key(|e| (e.0.start, e.0.end));
        let mut out = String::with_capacity(self.svg.len() + 4096);
        let mut at = 0;
        for (r, s) in &edits {
            out.push_str(&self.svg[at..r.start]);
            out.push_str(s);
            at = r.end;
        }
        out.push_str(&self.svg[at..]);
        resize(&out, all.expect("not empty").grow(10.0))
    }
}

/// Adapts the size declared on the root element.
fn resize(svg: &str, b: Rect) -> String {
    static STYLE: LazyLock<Regex> = LazyLock::new(|| Regex::new(r#"([";\s])(width|height):[^;"]*"#).unwrap());
    static ATTR: LazyLock<Regex> = LazyLock::new(|| Regex::new(r#"\s(width|height|viewBox)="[^"]*""#).unwrap());
    let start = svg.find("<svg").unwrap_or(0);
    let end = start + svg[start..].find('>').unwrap_or(0);
    let (w, h) = (f(b.w()), f(b.h()));
    let size = |name: &str| if name == "width" { w.clone() } else { h.clone() };
    let tag = STYLE.replace_all(&svg[start..end], |c: &regex::Captures| format!("{}{}:{}px", &c[1], &c[2], size(&c[2])));
    let tag = ATTR.replace_all(&tag, |c: &regex::Captures| {
        if &c[1] == "viewBox" {
            format!(r#" viewBox="{} {} {w} {h}""#, f(b.x1), f(b.y1))
        } else {
            format!(r#" {}="{}px""#, &c[1], size(&c[1]))
        }
    });
    format!("{}{}{}", &svg[..start], tag, &svg[end..])
}

/// Compact number: at most two decimals.
fn f(v: f64) -> String {
    let s = format!("{v:.2}");
    let s = s.trim_end_matches('0').trim_end_matches('.');
    if s == "-0" { "0".into() } else { s.into() }
}

fn path_data(r: &Route, oa: usize, ga: f64, ob: usize, gb: f64) -> String {
    let mut p = r.pts.clone();
    let n = p.len();
    p[0] = p[0].plus(DX[oa] * ga, DY[oa] * ga);
    p[n - 1] = p[n - 1].plus(DX[ob] * gb, DY[ob] * gb);
    let mut d = format!("M{},{}", f(p[0].x), f(p[0].y));
    for w in p.windows(3) {
        let (a, b, c) = (w[0], w[1], w[2]);
        let k = (a.dist(b).min(b.dist(c)) / 2.0).min(4.0); // rounded corner
        let toward = |q: Pt| pt(b.x + (q.x - b.x) * k / q.dist(b), b.y + (q.y - b.y) * k / q.dist(b));
        let (i, o) = (toward(a), toward(c));
        d += &format!(" L{},{} Q{},{} {},{}", f(i.x), f(i.y), f(b.x), f(b.y), f(o.x), f(o.y));
    }
    d + &format!(" L{},{}", f(p[n - 1].x), f(p[n - 1].y))
}

/// Direction in which the line leaves towards the box, averaged over a few pixels.
fn dir_out(line: &[Seg], start: bool) -> f64 {
    let end = if start { line[0].a } else { line[line.len() - 1].b };
    let mut back = end;
    for i in 0..line.len() {
        if back.dist(end) >= 2.0 {
            break;
        }
        back = if start { line[i].b } else { line[line.len() - 1 - i].a };
    }
    seg(back, end).angle()
}

fn glyph(sh: &[Shape], els: &[usize], end: Pt, angle: f64) -> Glyph {
    let (si, co) = angle.sin_cos();
    let (mut front, mut rear, mut half) = (0.0f64, 0.0f64, 0.0f64);
    for p in els.iter().flat_map(|&i| &sh[i].segs).flat_map(|s| [s.a, s.b]) {
        let (dx, dy) = (p.x - end.x, p.y - end.y);
        front = front.max(dx * co + dy * si);
        rear = rear.min(dx * co + dy * si);
        half = half.max((dy * co - dx * si).abs());
    }
    Glyph {
        els: els.iter().map(|&i| sh[i].at).collect(),
        tip: Some(end.plus(front * co, front * si)),
        angle,
        depth: front - rear,
        half,
        gap: front,
    }
}

fn label(sh: &[Shape], els: &[usize], place: Place) -> Label {
    let r = els.iter().filter_map(|&i| bbox(&sh[i].segs)).reduce(|a, b| a.union(b));
    Label {
        els: els.iter().map(|&i| sh[i].at).collect(),
        pointers: vec![],
        rect: r.expect("shapes are not empty"),
        place,
        dir: 0.0,
        placed: None,
    }
}

/// Number of quoted cardinalities on an arrow: `A "1" *-- "n" B : label` or `A --> B : "1" label "n"`.
pub fn cardinalities(code: &str) -> usize {
    static LEAD: LazyLock<Regex> = LazyLock::new(|| Regex::new(r#"\s:\s*("[^"]+")?.*?("[^"]+")?\s*$"#).unwrap());
    static TAIL: LazyLock<Regex> = LazyLock::new(|| Regex::new(r"\s:\s.*$").unwrap());
    static ARROW: LazyLock<Regex> = LazyLock::new(|| {
        let ink = r"[\-.=~<>*o|\#{}+^()@\\/x]*";
        let style = r"(?:\[[^\]]*\])?";
        let dir = "(?:left|right|up|down|le|ri|do|[lrud])?";
        Regex::new(&format!(r#"(?:\S+|"[^"]*")\s*("[^"]*")?\s*{ink}[\-.=~]{style}{dir}{style}{ink}\s*("[^"]*")?\s*\S.*$"#)).unwrap()
    });
    if let Some(c) = LEAD.captures(code) {
        if c.get(1).is_some() {
            return 1 + usize::from(c.get(2).is_some());
        }
    }
    let code = TAIL.replace(code, "");
    ARROW.captures(code.trim()).map_or(0, |c| usize::from(c.get(1).is_some()) + usize::from(c.get(2).is_some()))
}

impl Scene {
    /// Surrounding room needed around the drawing so that arrows can go around it.
    pub fn bounds(&self, cfg: &Config) -> Rect {
        let pad = cfg.pitch * (6.0 + (self.links.len() as f64 / 4.0).min(20.0));
        let all = self.nodes.iter().map(|n| n.rect).chain(self.texts.iter().copied()).reduce(|a, b| a.union(b));
        all.expect("not empty").grow(pad)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn counts_cardinalities() {
        for (n, code) in [
            (0, "A --> B"),
            (0, "A --> B : dit \"bonjour\" fort"),
            (2, "A \"1\" *-- \"n\" B : contient"),
            (1, "A --> \"1\" B"),
            (1, "A \"0..1\" o-- B"),
            (1, "A <--> B : \"x\" texte"),
            (2, "A -[#red,dashed]right-> B : \"1\" texte \"2\""),
            (2, "Order \"1\" o-up- \"0..*\" Line"),
        ] {
            assert_eq!(cardinalities(code), n, "{code}");
        }
    }

    #[test]
    fn resizes_the_root_element_only() {
        let s = r#"<svg style="width:10px;height:20px;background:#FFF;" width="10px" height="20px" viewBox="0 0 10 20"><rect width="3"/></svg>"#;
        assert_eq!(
            resize(s, rect(-5.0, 0.0, 15.0, 30.0)),
            r#"<svg style="width:20px;height:30px;background:#FFF;" width="20px" height="30px" viewBox="-5 0 20 30"><rect width="3"/></svg>"#
        );
    }
}
