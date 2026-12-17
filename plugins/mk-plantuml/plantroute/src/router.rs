//! Arrow routing on a grid.
//!
//! 1. negotiated congestion (PathFinder): every arrow takes its best path, shared spots get dearer until nobody shares;
//! 2. hard constraints: each arrow is re-routed alone, or pushes others aside, as long as the total gets shorter.

use crate::geom::*;
use crate::model::*;
use crate::{Config, Failure};
use std::cmp::Ordering;
use std::collections::{BinaryHeap, HashMap};
use std::f64::consts::SQRT_2;
use std::time::{Duration, Instant};

/// Arrows keep at least this distance from boxes.
pub const NODE_MARGIN: f64 = 6.0;
pub const TEXT_MARGIN: f64 = 3.0;
pub const LABEL_MARGIN: f64 = 2.5;
/// Price of one pixel away from the middle of a side: only decides between equal lengths.
const OFF_CENTRE: f64 = 0.05;
const EXCLUSIVE: u8 = 4;

/// How conflicts with other arrows are priced.
#[derive(Clone, Copy)]
pub enum Conflicts {
    Forbidden,
    Cost(f64),
}

/// One end of an arrow: from the box to the first vertex where it may turn.
struct Stub {
    port: Port,
    start: usize,
    dir: usize,
    inner: Vec<usize>,
    len: f64,
}

struct Open {
    key: f64,
    state: u32,
}
impl PartialEq for Open {
    fn eq(&self, o: &Self) -> bool {
        self.cmp(o) == Ordering::Equal
    }
}
impl Eq for Open {}
impl PartialOrd for Open {
    fn partial_cmp(&self, o: &Self) -> Option<Ordering> {
        Some(self.cmp(o))
    }
}
impl Ord for Open {
    fn cmp(&self, o: &Self) -> Ordering {
        o.key.total_cmp(&self.key).then(o.state.cmp(&self.state))
    }
}

#[derive(Default)]
struct Scratch {
    g: Vec<f64>,
    from: Vec<u32>,
    seen: Vec<u32>,
    stamp: u32,
    heap: BinaryHeap<Open>,
}

pub struct Router<'c> {
    pub cfg: &'c Config,
    pub sc: Scene,
    x0: f64,
    y0: f64,
    nx: usize,
    ny: usize,
    /// Vertices and edges (by axis 0..=3) closed by boxes and texts.
    block_v: Vec<bool>,
    block_e: [Vec<bool>; 4],
    /// Same, for space held by labels: counters, can be released.
    keep_v: Vec<u16>,
    keep_e: [Vec<u16>; 4],
    pub kept: Vec<((usize, usize), Rect)>,
    /// Usage of each vertex, by kind of use.
    occ: Vec<[u16; 5]>,
    diag: [Vec<u16>; 2],
    occ_slot: Vec<u16>,
    pub hist: Vec<f64>,
    hist_slot: Vec<f64>,
    scratch: Scratch,
}

fn perp(axis: u8) -> usize {
    (axis ^ 2) as usize
}
fn turn(a: usize, b: usize) -> usize {
    let t = a.abs_diff(b);
    t.min(8 - t)
}

impl<'c> Router<'c> {
    pub fn new(cfg: &'c Config, sc: Scene) -> Result<Self, Failure> {
        let b = sc.bounds(cfg);
        let nx = (b.w() / cfg.pitch).ceil() as usize + 1;
        let ny = (b.h() / cfg.pitch).ceil() as usize + 1;
        let n = nx * ny;
        let mut r = Router {
            cfg,
            sc,
            x0: b.x1,
            y0: b.y1,
            nx,
            ny,
            block_v: vec![false; n],
            block_e: std::array::from_fn(|_| vec![false; n]),
            keep_v: vec![0; n],
            keep_e: std::array::from_fn(|_| vec![0; n]),
            kept: vec![],
            occ: vec![[0; 5]; n],
            diag: std::array::from_fn(|_| vec![0; n]),
            occ_slot: vec![],
            hist: vec![0.0; n],
            hist_slot: vec![],
            scratch: Scratch { g: vec![0.0; n * 8], from: vec![0; n * 8], seen: vec![0; n * 8], ..Default::default() },
        };
        r.snap_junctions();
        r.close_obstacles();
        let mut slots = 0;
        for i in 0..r.sc.nodes.len() {
            r.sc.nodes[i].ports = std::array::from_fn(|side| r.ports(i, side, &mut slots));
        }
        r.occ_slot = vec![0; slots];
        r.hist_slot = vec![0.0; slots];
        r.check_capacity()?;
        for k in 0..r.sc.links.len() {
            r.sc.links[k].forbidden = r.forbidden(k);
        }
        Ok(r)
    }

    // ------------------------------------------------------------ grid

    fn id(&self, i: usize, j: usize) -> usize {
        j * self.nx + i
    }
    fn gx(&self, i: usize) -> f64 {
        self.x0 + i as f64 * self.cfg.pitch
    }
    fn gy(&self, j: usize) -> f64 {
        self.y0 + j as f64 * self.cfg.pitch
    }
    pub fn at(&self, v: usize) -> Pt {
        pt(self.gx(v % self.nx), self.gy(v / self.nx))
    }
    /// First / last grid line inside [v, ...] / [..., v], possibly out of the grid.
    fn lo(&self, v: f64, o: f64) -> i64 {
        ((v - o) / self.cfg.pitch - EPS).ceil() as i64
    }
    fn hi(&self, v: f64, o: f64) -> i64 {
        ((v - o) / self.cfg.pitch + EPS).floor() as i64
    }
    /// Vertices in a rectangle, widened by `ring` grid steps.
    fn within(&self, r: &Rect, ring: i64) -> Vec<(usize, usize)> {
        let clip = |v: i64, n: usize| v.clamp(0, n as i64) as usize;
        let (i1, i2) = (clip(self.lo(r.x1, self.x0) - ring, self.nx), clip(self.hi(r.x2, self.x0) + ring + 1, self.nx));
        let (j1, j2) = (clip(self.lo(r.y1, self.y0) - ring, self.ny), clip(self.hi(r.y2, self.y0) + ring + 1, self.ny));
        (j1..j2).flat_map(|j| (i1..i2).map(move |i| (i, j))).collect()
    }
    /// Vertices strictly inside `soft`, and edges cutting `hard`.
    fn covered(&self, soft: &Rect, hard: &Rect) -> (Vec<usize>, Vec<(usize, usize)>) {
        let (mut v, mut e) = (vec![], vec![]);
        for (i, j) in self.within(&soft.union(*hard), 1) {
            let (n, p) = (self.id(i, j), pt(self.gx(i), self.gy(j)));
            if soft.has(p) {
                v.push(n);
            }
            for a in 0..4 {
                if hard.cut_by(p, p.plus(DX[a] * self.cfg.pitch, DY[a] * self.cfg.pitch)) {
                    e.push((a, n));
                }
            }
        }
        (v, e)
    }

    fn snap_junctions(&mut self) {
        let (p, x0, y0) = (self.cfg.pitch, self.x0, self.y0);
        for n in self.sc.nodes.iter_mut().filter(|n| n.point) {
            let c = n.rect.center();
            let s = pt(x0 + ((c.x - x0) / p).round() * p, y0 + ((c.y - y0) / p).round() * p);
            n.rect = rect(s.x, s.y, s.x, s.y).grow(3.0);
            n.outline = n.rect.sides().to_vec();
        }
    }

    fn close_obstacles(&mut self) {
        let boxes = self.sc.nodes.iter().filter(|n| !n.cluster).map(|n| (n.rect, NODE_MARGIN));
        let all: Vec<(Rect, f64)> = boxes.chain(self.sc.texts.iter().map(|t| (*t, TEXT_MARGIN))).collect();
        for (r, margin) in all {
            let (v, e) = self.covered(&r.grow(margin), &r.grow(3.0));
            v.into_iter().for_each(|n| self.block_v[n] = true);
            e.into_iter().for_each(|(a, n)| self.block_e[a][n] = true);
        }
        // running on top of a package border is forbidden, crossing it is not
        for f in self.sc.frames.clone() {
            let (h, v) = ((f.a.y - f.b.y).abs() < 0.5, (f.a.x - f.b.x).abs() < 0.5);
            if h == v {
                continue;
            }
            let b = f.bbox();
            let (axis, b) = if h {
                (0, rect(b.x1 - self.cfg.pitch, b.y1 - 3.0, b.x2, b.y2 + 3.0))
            } else {
                (2, rect(b.x1 - 3.0, b.y1 - self.cfg.pitch, b.x2 + 3.0, b.y2))
            };
            for (i, j) in self.within(&b, 0) {
                let n = self.id(i, j);
                self.block_e[axis][n] = true;
            }
        }
    }

    pub fn keep(&mut self, label: (usize, usize), r: Rect) {
        self.release(label);
        self.kept.push((label, r));
        self.hold(r, 1);
    }
    pub fn release(&mut self, label: (usize, usize)) {
        if let Some(i) = self.kept.iter().position(|k| k.0 == label) {
            let r = self.kept.remove(i).1;
            self.hold(r, -1);
        }
    }
    fn hold(&mut self, r: Rect, d: i16) {
        let m = r.grow(LABEL_MARGIN);
        let (v, e) = self.covered(&m, &m);
        v.into_iter().for_each(|n| self.keep_v[n] = self.keep_v[n].wrapping_add_signed(d));
        e.into_iter().for_each(|(a, n)| self.keep_e[a][n] = self.keep_e[a][n].wrapping_add_signed(d));
    }

    fn ports(&self, i: usize, side: usize, slots: &mut usize) -> Vec<Option<Port>> {
        let n = &self.sc.nodes[i];
        let (r, horiz) = (n.rect, side % 2 == 0);
        let (a, b, size) = if horiz { (r.y1, r.y2, r.w()) } else { (r.x1, r.x2, r.h()) };
        let (cnt, o) = if horiz { (self.ny, self.y0) } else { (self.nx, self.x0) };
        let base = *slots;
        *slots += cnt;
        let inset = if b - a > 24.0 && n.caption.is_empty() { 5.0 } else { 0.5 };
        let sunk = match bbox(&n.outline).filter(|_| !n.caption.is_empty()) {
            Some(c) => [r.x2 - c.x2, r.y2 - c.y2, c.x1 - r.x1, c.y1 - r.y1][side],
            None => 0.0,
        };
        let mut out = vec![None; cnt];
        // prefer spots where the outline is close to its bounding box (round shapes)
        for depth in [5.0f64.min(size / 2.0), 9.0f64.min(size / 2.0), size / 2.0] {
            let (from, to) = (self.lo(a + inset, o).max(1), self.hi(b - inset, o).min(cnt as i64 - 2));
            for l in from..=to {
                let c = o + l as f64 * self.cfg.pitch;
                let inside = penetration(n, side, c);
                if inside > depth + sunk + EPS {
                    continue;
                }
                let edge = match side {
                    0 => pt(r.x2, c),
                    1 => pt(c, r.y2),
                    2 => pt(r.x1, c),
                    _ => pt(c, r.y1),
                };
                let tip = edge.plus(-DX[side * 2] * inside, -DY[side * 2] * inside);
                if n.caption.iter().any(|t| t.grow(1.0).cut_by(edge, tip)) {
                    continue;
                }
                let l = l as usize;
                out[l] = Some(Port { node: i, side, line: l, slot: base + l, tip, edge, off: (c - (a + b) / 2.0).abs() });
            }
            if out.iter().any(Option::is_some) {
                break;
            }
        }
        out
    }

    /// Spreading boxes never gives one more attachment points: say so at once rather than searching for nothing.
    fn check_capacity(&self) -> Result<(), Failure> {
        for (i, n) in self.sc.nodes.iter().enumerate() {
            let used: usize = self.sc.links.iter().map(|k| usize::from(k.a == i) + usize::from(k.b == i)).sum();
            let room = n.ports.iter().flatten().flatten().count();
            if used > room {
                return Err(Failure::Fatal(format!(
                    "« {} » porte {used} flèches mais n'a que {room} points d'accroche distincts. \
                     Agrandissez la boîte (nom sur plusieurs lignes, description) ou réduisez --pitch",
                    n.name
                )));
            }
        }
        Ok(())
    }

    pub fn related(&self, k: usize, c: usize) -> bool {
        let (n, l) = (&self.sc.nodes, &self.sc.links[k]);
        let (r, a, b) = (&n[c].rect, &n[l.a], &n[l.b]);
        c == l.a
            || c == l.b
            || r.encloses(&a.rect)
            || r.encloses(&b.rect)
            || (a.cluster && a.rect.encloses(r))
            || (b.cluster && b.rect.encloses(r))
    }

    /// Packages the arrow has nothing to do with, plus the inside of a package it points to from outside.
    fn forbidden(&self, k: usize) -> Vec<bool> {
        let mut f = vec![false; self.nx * self.ny];
        let l = &self.sc.links[k];
        for (c, n) in self.sc.nodes.iter().enumerate().filter(|(_, n)| n.cluster) {
            let end = c == l.a || c == l.b;
            let other = if c == l.a { l.b } else { l.a };
            let pass = if end {
                l.a != l.b && n.rect.encloses(&self.sc.nodes[other].rect)
            } else {
                !self.cfg.avoid_packages || self.related(k, c)
            };
            if pass {
                continue;
            }
            let r = n.rect.grow(if end { NODE_MARGIN - 1.0 } else { self.cfg.pitch / 2.0 });
            for (i, j) in self.within(&r, 0) {
                f[self.id(i, j)] = true;
            }
        }
        f
    }

    // ------------------------------------------------------------ ends of an arrow

    fn stubs(&self, k: usize, first: bool) -> Vec<Stub> {
        let l = &self.sc.links[k];
        let (node, glyph) = if first { (l.a, &l.ga) } else { (l.b, &l.gb) };
        let looped = l.a == l.b;
        let need = NODE_MARGIN.max(glyph.depth + 4.0).max(if looped { 14.0 } else { 0.0 });
        let flip = if self.sc.inward(k, first) { 4 } else { 0 };
        let p = self.cfg.pitch;
        let mut out = vec![];
        for port in self.sc.nodes[node].ports.iter().flatten().flatten() {
            if looped && (port.side % 2 == 0) != first {
                continue;
            }
            let o = (port.side * 2 + flip) % 8;
            let e = port.edge;
            // vertices on the line, from the box outwards
            let (mut i, mut j) = match o {
                0 => (self.lo(e.x + EPS, self.x0), port.line as i64),
                4 => (self.hi(e.x - EPS, self.x0), port.line as i64),
                2 => (port.line as i64, self.lo(e.y + EPS, self.y0)),
                _ => (port.line as i64, self.hi(e.y - EPS, self.y0)),
            };
            let mut inner = vec![];
            let start = loop {
                if i < 1 || j < 1 || i >= self.nx as i64 - 1 || j >= self.ny as i64 - 1 {
                    break None;
                }
                let v = self.id(i as usize, j as usize);
                if pt(self.x0 + i as f64 * p, self.y0 + j as f64 * p).dist(e) >= need - EPS {
                    break Some(v);
                }
                inner.push(v);
                i += DX[o] as i64;
                j += DY[o] as i64;
            };
            let Some(v) = start else { continue };
            if self.block_v[v] || self.keep_v[v] > 0 || l.forbidden[v] || !self.clear(k, e, self.at(v), &[node]) {
                continue;
            }
            out.push(Stub { port: *port, start: v, dir: o, inner, len: port.tip.dist(self.at(v)) });
        }
        out
    }

    /// Straight piece next to a box: must avoid every other box and text, and not follow a border.
    fn clear(&self, k: usize, a: Pt, b: Pt, own: &[usize]) -> bool {
        let s = seg(a, b);
        let nodes = self.sc.nodes.iter().enumerate();
        !nodes.clone().any(|(i, n)| !n.cluster && !own.contains(&i) && n.rect.grow(3.0).cut_by(a, b))
            && !self.sc.texts.iter().any(|t| t.grow(TEXT_MARGIN).cut_by(a, b))
            && !self.kept.iter().any(|t| t.1.grow(LABEL_MARGIN).cut_by(a, b))
            && !self.sc.frames.iter().any(|f| s.follows(f, 3.0))
            && !(self.cfg.avoid_packages
                && nodes.clone().any(|(i, n)| n.cluster && n.rect.grow(1.0).cut_by(a, b) && !self.related(k, i)))
    }

    // ------------------------------------------------------------ occupancy

    fn apply(&mut self, r: &Route, d: i16) {
        for &(v, u) in &r.cells {
            let o = &mut self.occ[v][u as usize];
            *o = o.wrapping_add_signed(d);
        }
        for &s in &r.slots {
            self.occ_slot[s] = self.occ_slot[s].wrapping_add_signed(d);
        }
        for &(a, c) in &r.diag {
            self.diag[a][c] = self.diag[a][c].wrapping_add_signed(d);
        }
    }

    /// Takes the route of a link off the grid.
    pub fn lift(&mut self, k: usize) -> Option<Route> {
        let r = self.sc.links[k].route.take()?;
        self.apply(&r, -1);
        Some(r)
    }
    pub fn lay(&mut self, k: usize, r: Route) {
        self.apply(&r, 1);
        self.sc.links[k].route = Some(r);
    }

    fn clashes(&self, v: usize, u: u8) -> u16 {
        let o = &self.occ[v];
        let t: u16 = o.iter().sum();
        if u == EXCLUSIVE { t } else { t - o[perp(u)] }
    }
    fn crossed(&self, v: usize, u: u8) -> u16 {
        if u == EXCLUSIVE { 0 } else { self.occ[v][perp(u)] }
    }
    fn route_clashes(&self, r: &Route) -> u32 {
        r.cells.iter().map(|&(v, u)| self.clashes(v, u) as u32).sum::<u32>()
            + r.slots.iter().map(|&s| self.occ_slot[s] as u32).sum::<u32>()
    }

    fn slots(&self, p: &Port, g: &Glyph) -> Vec<usize> {
        if g.half + 4.0 <= self.cfg.pitch - 0.4 { vec![p.slot] } else { vec![p.slot - 1, p.slot, p.slot + 1] }
    }

    fn price(&self, v: usize, u: u8, mode: Conflicts, cross: f64) -> f64 {
        let c = self.clashes(v, u) as f64;
        let x = cross * self.crossed(v, u) as f64;
        match mode {
            Conflicts::Forbidden if c > 0.0 => f64::INFINITY,
            Conflicts::Forbidden => x,
            Conflicts::Cost(p) => c * p + self.hist[v] + x,
        }
    }
    fn price_end(&self, p: &Port, g: &Glyph, inner: &[usize], mode: Conflicts) -> f64 {
        let mut t = OFF_CENTRE * p.off;
        for s in self.slots(p, g) {
            let o = self.occ_slot[s] as f64;
            t += match mode {
                Conflicts::Forbidden if o > 0.0 => return f64::INFINITY,
                Conflicts::Forbidden => 0.0,
                Conflicts::Cost(c) => o * c + self.hist_slot[s],
            };
        }
        t + inner.iter().map(|&v| self.price(v, EXCLUSIVE, mode, 0.0)).sum::<f64>()
    }

    // ------------------------------------------------------------ shortest path (A*)

    fn heuristic(&self, v: usize, g: &Rect) -> f64 {
        let p = self.at(v);
        let dx = (g.x1 - p.x).max(p.x - g.x2).max(0.0);
        let dy = (g.y1 - p.y).max(p.y - g.y2).max(0.0);
        if self.cfg.octo { dx.max(dy) + (SQRT_2 - 1.0) * dx.min(dy) } else { dx + dy }
    }

    /// Grid cell crossed by a diagonal step, and which of its two diagonals.
    fn cell(&self, v: usize, o: usize) -> (usize, usize) {
        let i = v % self.nx - usize::from(DX[o] < 0.0);
        let j = v / self.nx - usize::from(DY[o] < 0.0);
        (usize::from(o % 4 != 1), self.id(i, j))
    }

    /// Cheapest route of one link, given the arrows currently on the grid.
    pub fn search(&mut self, k: usize, mode: Conflicts, bend: f64, cross: f64) -> Option<Route> {
        let mut s = std::mem::take(&mut self.scratch);
        let r = self.search_in(&mut s, k, mode, bend, cross);
        self.scratch = s;
        r
    }

    fn search_in(&self, s: &mut Scratch, k: usize, mode: Conflicts, bend: f64, cross: f64) -> Option<Route> {
        let l = &self.sc.links[k];
        s.heap.clear();
        s.stamp += 1;
        let stamp = s.stamp;
        let ends = self.stubs(k, false);
        let mut goals: HashMap<usize, Vec<&Stub>> = HashMap::new();
        let mut area: Option<Rect> = None;
        for t in &ends {
            goals.entry(t.start).or_default().push(t);
            let p = self.at(t.start);
            let r = rect(p.x, p.y, p.x, p.y);
            area = Some(area.map_or(r, |a| a.union(r)));
        }
        let starts = self.stubs(k, true);
        let mut start_of: HashMap<u32, usize> = HashMap::new();
        if let Some(area) = &area {
            for (i, t) in starts.iter().enumerate() {
                let c = t.len + self.price_end(&t.port, &l.ga, &t.inner, mode);
                let st = t.start * 8 + t.dir;
                if c.is_finite() && (s.seen[st] != stamp || c < s.g[st]) {
                    s.seen[st] = stamp;
                    s.g[st] = c;
                    s.from[st] = u32::MAX;
                    start_of.insert(st as u32, i);
                    s.heap.push(Open { key: c + self.heuristic(t.start, area), state: st as u32 });
                }
            }
        }
        let mut best = f64::INFINITY;
        let mut found: Option<(u32, &Stub)> = None;
        let step = if self.cfg.octo { 1 } else { 2 };
        let use_of = |d: usize, t: usize| if t == 0 { (d % 4) as u8 } else { EXCLUSIVE };
        while let Some(Open { key, state }) = s.heap.pop() {
            if key >= best {
                break;
            }
            let area = area.as_ref()?;
            let (v, d) = (state as usize >> 3, state as usize & 7);
            let here = s.g[state as usize];
            if key > here + self.heuristic(v, area) + EPS {
                continue; // outdated entry
            }
            let straight = here + self.price(v, (d % 4) as u8, mode, cross);
            let bent = here + self.price(v, EXCLUSIVE, mode, cross);
            let leave = |t: usize| if t == 0 { straight } else { bent + t as f64 * bend / 2.0 };
            for t in goals.get(&v).into_iter().flatten() {
                let turns = turn(d, (t.dir + 4) % 8);
                if turns <= 2 {
                    let c = leave(turns) + t.len + self.price_end(&t.port, &l.gb, &t.inner, mode);
                    if c < best {
                        best = c;
                        found = Some((state, t));
                    }
                }
            }
            let (i, j) = (v % self.nx, v / self.nx);
            for o in (0..8).step_by(step) {
                let turns = turn(d, o);
                if turns > 2 {
                    continue;
                }
                let (i2, j2) = (i as i64 + DX[o] as i64, j as i64 + DY[o] as i64);
                if i2 < 0 || j2 < 0 || i2 >= self.nx as i64 || j2 >= self.ny as i64 {
                    continue;
                }
                let w = self.id(i2 as usize, j2 as usize);
                let (axis, from) = if o < 4 { (o, v) } else { (o - 4, w) };
                if self.block_v[w] || self.keep_v[w] > 0 || l.forbidden[w] || self.block_e[axis][from] || self.keep_e[axis][from] > 0 {
                    continue;
                }
                let mut c = leave(turns) + if o % 2 == 0 { self.cfg.pitch } else { self.cfg.pitch * SQRT_2 };
                if o % 2 == 1 {
                    let (a, cell) = self.cell(v, o);
                    c += cross * self.diag[1 - a][cell] as f64;
                }
                let st = w * 8 + o;
                if c < best && (s.seen[st] != stamp || c < s.g[st] - EPS) {
                    s.seen[st] = stamp;
                    s.g[st] = c;
                    s.from[st] = state;
                    s.heap.push(Open { key: c + self.heuristic(w, area), state: st as u32 });
                }
            }
        }
        if let Some(r) = self.direct(k, mode, cross, best) {
            return Some(r);
        }
        let (state, goal) = found?;
        let mut path = vec![state];
        while s.from[path[path.len() - 1] as usize] != u32::MAX {
            path.push(s.from[path[path.len() - 1] as usize]);
        }
        path.reverse();
        let a = &starts[start_of[&path[0]]];
        Some(self.assemble(k, &path, a, goal, use_of))
    }

    fn assemble(&self, k: usize, path: &[u32], a: &Stub, goal: &Stub, use_of: impl Fn(usize, usize) -> u8) -> Route {
        let l = &self.sc.links[k];
        let mut r = Route {
            pa: a.port,
            pb: goal.port,
            pts: vec![a.port.tip],
            cells: a.inner.iter().map(|&v| (v, EXCLUSIVE)).collect(),
            slots: [self.slots(&a.port, &l.ga), self.slots(&goal.port, &l.gb)].concat(),
            diag: vec![],
            len: a.len + goal.len,
            bends: 0,
        };
        for (x, &s) in path.iter().enumerate() {
            let (v, d) = (s as usize >> 3, s as usize & 7);
            let next = path.get(x + 1).map(|n| *n as usize & 7);
            let o = next.unwrap_or((goal.dir + 4) % 8);
            let t = turn(d, o);
            r.cells.push((v, use_of(d, t)));
            if t > 0 {
                r.pts.push(self.at(v));
                r.bends += t;
            }
            if next.is_some() {
                r.len += if o % 2 == 0 { self.cfg.pitch } else { self.cfg.pitch * SQRT_2 };
                if o % 2 == 1 {
                    r.diag.push(self.cell(v, o));
                }
            }
        }
        r.pts.push(goal.port.tip);
        r.cells.extend(goal.inner.iter().map(|&v| (v, EXCLUSIVE)));
        r
    }

    /// Straight line between two facing boxes, usable even when the gap is too small for two full stubs.
    fn direct(&self, k: usize, mode: Conflicts, cross: f64, mut limit: f64) -> Option<Route> {
        let l = &self.sc.links[k];
        if l.a == l.b || self.sc.inward(k, true) || self.sc.inward(k, false) {
            return None;
        }
        let (na, nb) = (&self.sc.nodes[l.a], &self.sc.nodes[l.b]);
        let mut best = None;
        for side in 0..4 {
            for (a, b) in na.ports[side].iter().zip(&nb.ports[(side + 2) % 4]) {
                let (Some(a), Some(b)) = (a, b) else { continue };
                let o = side * 2;
                let gap = (b.edge.x - a.edge.x) * DX[o] + (b.edge.y - a.edge.y) * DY[o];
                if gap < l.ga.depth + l.gb.depth + 4.0 || !self.clear(k, a.edge, b.edge, &[l.a, l.b]) {
                    continue;
                }
                let hor = side % 2 == 0;
                let (p, org) = if hor { (a.edge.x.min(b.edge.x), self.x0) } else { (a.edge.y.min(b.edge.y), self.y0) };
                let len = a.tip.dist(b.tip);
                let mut c = len + self.price_end(a, &l.ga, &[], mode) + self.price_end(b, &l.gb, &[], mode);
                let mut cells = vec![];
                for x in self.lo(p + EPS, org)..=self.hi(p + gap - EPS, org) {
                    let v = if hor { self.id(x as usize, a.line) } else { self.id(a.line, x as usize) };
                    let q = self.at(v);
                    let near = q.dist(a.edge) < NODE_MARGIN.max(l.ga.depth + 4.0) || q.dist(b.edge) < NODE_MARGIN.max(l.gb.depth + 4.0);
                    let u = if near { EXCLUSIVE } else if hor { 0 } else { 2 };
                    c += self.price(v, u, mode, cross);
                    cells.push((v, u));
                }
                if c < limit {
                    limit = c;
                    let slots = [self.slots(a, &l.ga), self.slots(b, &l.gb)].concat();
                    best = Some(Route { pa: *a, pb: *b, pts: vec![a.tip, b.tip], cells, slots, diag: vec![], len, bends: 0 });
                }
            }
        }
        best
    }

    // ------------------------------------------------------------ optimisation

    pub fn crossings(&self) -> usize {
        let one = |r: &Route| {
            r.cells.iter().map(|&(v, u)| self.crossed(v, u) as usize).sum::<usize>()
                + r.diag.iter().map(|&(a, c)| self.diag[1 - a][c] as usize).sum::<usize>()
        };
        self.routes().map(one).sum::<usize>() / 2
    }
    pub fn routes(&self) -> impl Iterator<Item = &Route> {
        self.sc.links.iter().filter_map(|k| k.route.as_ref())
    }
    /// What the optimiser minimises: length, then bends and crossings at their price in pixels.
    pub fn total(&self) -> f64 {
        let own = |r: &Route| r.len + self.cfg.bend * r.bends as f64 / 2.0 + OFF_CENTRE * (r.pa.off + r.pb.off);
        self.routes().map(own).sum::<f64>() + self.cfg.crossing * self.crossings() as f64
    }

    pub fn solve(&mut self) -> Result<(), Failure> {
        for k in 0..self.sc.links.len() {
            let r = self.search(k, Conflicts::Forbidden, 0.0, 0.0);
            self.sc.links[k].solo = r.ok_or_else(|| self.no_way(k))?.len;
        }
        self.negotiate(false)?;
        self.improve();
        self.place_labels()?;
        self.polish();
        let errors = self.verify();
        match errors.first() {
            None => Ok(()),
            Some(e) => Err(Failure::Retry(format!("contrôle refusé : {e} ({} problème(s))", errors.len()))),
        }
    }

    fn no_way(&self, k: usize) -> Failure {
        Failure::Retry(format!("pas de passage pour {}", self.sc.links[k].name))
    }

    /// Negotiated congestion. In repair mode, arrows already on the grid without conflict stay where they are.
    pub fn negotiate(&mut self, repair: bool) -> Result<(), Failure> {
        let mut order: Vec<usize> = (0..self.sc.links.len()).collect();
        order.sort_by(|&a, &b| self.sc.links[a].solo.total_cmp(&self.sc.links[b].solo));
        let mut pres = self.cfg.pitch;
        let mut bad = 0;
        for it in 0..80 {
            for &k in &order {
                if let Some(r) = self.lift(k) {
                    if (it > 1 || repair) && self.route_clashes(&r) == 0 {
                        self.lay(k, r);
                        continue;
                    }
                }
                let r = self.search(k, Conflicts::Cost(pres), self.cfg.bend, self.cfg.crossing);
                let r = r.ok_or_else(|| self.no_way(k))?;
                self.lay(k, r);
            }
            bad = 0;
            for &k in &order {
                let r = self.lift(k).expect("routed above");
                for &(v, u) in &r.cells {
                    if self.clashes(v, u) > 0 {
                        self.hist[v] += self.cfg.pitch / 2.0;
                        bad += 1;
                    }
                }
                for &s in &r.slots {
                    if self.occ_slot[s] > 0 {
                        self.hist_slot[s] += self.cfg.pitch / 2.0;
                        bad += 1;
                    }
                }
                self.lay(k, r);
            }
            if bad == 0 {
                return Ok(());
            }
            pres = (pres * 1.5).min(5000.0);
        }
        Err(Failure::Retry(format!("pas assez de place pour séparer toutes les flèches ({bad} conflits)")))
    }

    /// Hard constraints from here on: re-route an arrow, or push others out of the way, only if it pays off.
    fn improve(&mut self) {
        let deadline = Instant::now() + Duration::from_secs_f64(self.cfg.effort);
        let n = self.sc.links.len();
        let mut best = self.total();
        let mut again = true;
        while again && Instant::now() < deadline {
            again = false;
            for k in 0..n {
                best = self.alone(k, best);
            }
            for k in 0..n {
                if Instant::now() > deadline {
                    break;
                }
                if let Some(now) = self.push_aside(k, best) {
                    best = now;
                    again = true;
                }
            }
        }
        // end on a state where no single arrow can be improved
        loop {
            let before = best;
            for k in 0..n {
                best = self.alone(k, best);
            }
            if best > before - 0.01 {
                break;
            }
        }
    }

    /// Re-routes one arrow, everything else fixed; keeps the result only if better. Returns the new total.
    pub fn alone(&mut self, k: usize, best: f64) -> f64 {
        let Some(old) = self.lift(k) else { return best };
        if let Some(r) = self.search(k, Conflicts::Forbidden, self.cfg.bend, self.cfg.crossing) {
            self.lay(k, r);
            let t = self.total();
            if t < best - 0.01 {
                return t;
            }
            self.lift(k);
        }
        self.lay(k, old);
        best
    }

    /// Gives one arrow its ideal route and re-routes those in the way. Undone unless the total improves.
    fn push_aside(&mut self, k: usize, best: f64) -> Option<f64> {
        let old = self.lift(k)?;
        let want = self.search(k, Conflicts::Cost(1e-3), self.cfg.bend, self.cfg.crossing);
        let Some(want) = want.filter(|w| self.route_clashes(w) > 0) else {
            self.lay(k, old);
            return None;
        };
        let mut undo = vec![(k, old)];
        for o in (0..self.sc.links.len()).filter(|&o| o != k) {
            let before = self.route_clashes(&want);
            let Some(r) = self.lift(o) else { continue };
            if self.route_clashes(&want) < before {
                undo.push((o, r));
            } else {
                self.lay(o, r);
            }
        }
        self.lay(k, want);
        let mut ok = true;
        for (o, _) in &undo[1..] {
            match self.search(*o, Conflicts::Forbidden, self.cfg.bend, self.cfg.crossing) {
                Some(r) => self.lay(*o, r),
                None => {
                    ok = false;
                    break;
                }
            }
        }
        if ok {
            let now = self.total();
            if now < best - 0.01 {
                return Some(now);
            }
        }
        for (o, _) in &undo {
            self.lift(*o);
        }
        for (o, r) in undo {
            self.lay(o, r);
        }
        None
    }
}

/// How far inside the bounding box the real outline is, looking from one side.
fn penetration(n: &Node, side: usize, c: f64) -> f64 {
    let horiz = side % 2 == 0;
    let split = |p: Pt| if horiz { (p.y, p.x) } else { (p.x, p.y) };
    let depth = |q: f64| [n.rect.x2 - q, n.rect.y2 - q, q - n.rect.x1, q - n.rect.y1][side];
    let mut best = f64::MAX;
    for s in &n.outline {
        let ((p1, q1), (p2, q2)) = (split(s.a), split(s.b));
        if p1.min(p2) > c || p1.max(p2) < c {
            continue;
        }
        best = if (p1 - p2).abs() < 1e-9 {
            best.min(depth(q1)).min(depth(q2))
        } else {
            best.min(depth(q1 + (q2 - q1) * (c - p1) / (p2 - p1)))
        };
    }
    best
}
