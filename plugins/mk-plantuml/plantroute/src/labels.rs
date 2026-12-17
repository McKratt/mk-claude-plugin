//! Label placement, and the final check on the resulting geometry.

use crate::geom::*;
use crate::model::*;
use crate::router::{Router, LABEL_MARGIN};
use crate::Failure;
use std::collections::VecDeque;

type Id = (usize, usize); // link, label

/// Room between two labels.
const LABEL_GAP: f64 = 2.0;

impl Router<'_> {
    fn label(&self, id: Id) -> &Label {
        &self.sc.links[id.0].labels[id.1]
    }
    fn ids(&self) -> Vec<Id> {
        let all = self.sc.links.iter().enumerate();
        all.flat_map(|(k, l)| (0..l.labels.len()).map(move |i| (k, i))).collect()
    }

    /// Area covered by the arrow head (or tail) of a routed link.
    fn head(&self, k: usize, first: bool) -> Rect {
        let l = &self.sc.links[k];
        let r = l.route.as_ref().expect("routed");
        let (g, p) = if first { (&l.ga, &r.pa) } else { (&l.gb, &r.pb) };
        let o = self.sc.out_dir(k, first);
        let b = seg(p.tip, p.tip.plus(DX[o] * g.depth, DY[o] * g.depth)).bbox();
        if DX[o] != 0.0 {
            rect(b.x1, b.y1 - g.half, b.x2, b.y2 + g.half)
        } else {
            rect(b.x1 - g.half, b.y1, b.x2 + g.half, b.y2)
        }
    }
    fn heads(&self, k: usize) -> [Rect; 2] {
        [self.head(k, true), self.head(k, false)]
    }
    fn solid(&self) -> Vec<Rect> {
        let boxes = self.sc.nodes.iter().filter(|n| !n.cluster).map(|n| n.rect);
        self.sc.texts.iter().copied().chain(boxes).collect()
    }
    fn solid_and_heads(&self) -> Vec<Rect> {
        let mut v = self.solid();
        v.extend((0..self.sc.links.len()).flat_map(|k| self.heads(k)));
        v
    }
    fn lines(&self) -> Vec<Seg> {
        self.sc.frames.iter().copied().chain(self.routes().flat_map(Route::segs)).collect()
    }

    /// Labels first try the free space; one that finds none takes a spot anyway and the arrows in the way move.
    pub fn place_labels(&mut self) -> Result<(), Failure> {
        let ids = self.ids();
        for round in 0.. {
            let (fixed, lines) = (self.solid_and_heads(), self.lines());
            let mut cands: Vec<Vec<Spot>> = vec![];
            for &id in &ids {
                let mut c = self.candidates(id, &fixed, &lines);
                if let Some(held) = self.kept.iter().find(|k| k.0 == id).map(|k| k.1) {
                    let same: Vec<Spot> = c.iter().filter(|s| s.rect == held).copied().collect();
                    if same.is_empty() { self.release(id) } else { c = same }
                }
                cands.push(c);
            }
            let mut stuck: Vec<usize> = (0..ids.len()).filter(|&i| cands[i].is_empty()).collect();
            if stuck.is_empty() {
                match assign(&ids, &cands) {
                    Ok(spots) => {
                        for (id, s) in ids.iter().zip(spots) {
                            self.sc.links[id.0].labels[id.1].placed = Some(s);
                        }
                        return Ok(());
                    }
                    Err(i) => stuck.push(i),
                }
            }
            if round > 40 + 2 * ids.len() {
                let name = &self.sc.links[ids[stuck[0]].0].name;
                return Err(Failure::Retry(format!("pas de place pour l'étiquette de {name}")));
            }
            for i in stuck {
                self.make_room(ids[i], round)?;
            }
        }
        unreachable!()
    }

    /// Reserves the least harmful spot for a label and re-routes whatever crosses it.
    fn make_room(&mut self, id: Id, round: usize) -> Result<(), Failure> {
        self.release(id);
        let k = id.0;
        let mut hard = self.solid();
        hard.extend(self.heads(k));
        hard.extend(self.kept.iter().map(|x| x.1.grow(1.0)));
        let own = self.sc.links[k].route.as_ref().expect("routed").segs();
        let lines: Vec<Seg> = self.sc.frames.iter().copied().chain(own).collect();
        let others: Vec<(usize, Vec<Seg>)> =
            (0..self.sc.links.len()).filter(|&o| o != k).map(|o| (o, self.sc.links[o].route.as_ref().expect("routed").segs())).collect();
        let price = |s: &Spot| {
            let w = s.rect.grow(LABEL_MARGIN);
            let cut = others.iter().filter(|o| o.1.iter().any(|z| w.cut_by(z.a, z.b))).count();
            // a growing dose of deterministic noise, so that successive rounds try something else
            let noise = (round as f64 * 7.3 + s.rect.x1 * 1.7 + s.rect.y1).sin().abs();
            s.cost + 40.0 * cut as f64 + 8.0 * round as f64 * noise
        };
        let spot = self.candidates(id, &hard, &lines).into_iter().min_by(|a, b| price(a).total_cmp(&price(b)));
        let Some(spot) = spot else {
            // the arrow itself is badly placed: make this way expensive and move it
            let r = self.lift(k).expect("routed");
            for (v, _) in r.cells {
                self.hist[v] += self.cfg.pitch * 3.0;
            }
            return self.negotiate(true);
        };
        self.keep(id, spot.rect);
        let w = spot.rect.grow(LABEL_MARGIN);
        let mut moved = false;
        for (o, segs) in others {
            if self.heads(o).iter().any(|h| w.hits(h)) || segs.iter().any(|z| w.cut_by(z.a, z.b)) {
                self.lift(o);
                moved = true;
            }
        }
        if moved { self.negotiate(true) } else { Ok(()) }
    }

    /// Labels are now obstacles. Shortens again, one arrow at a time, moving its own labels along.
    pub fn polish(&mut self) {
        for id in self.ids() {
            let r = self.label(id).placed.expect("placed").rect;
            self.keep(id, r);
        }
        let mut best = self.total();
        for _ in 0..6 {
            let before = best;
            for k in 0..self.sc.links.len() {
                let own: Vec<Id> = (0..self.sc.links[k].labels.len()).map(|i| (k, i)).collect();
                let mut spots: Vec<Spot> = own.iter().map(|&id| self.label(id).placed.expect("placed")).collect();
                own.iter().for_each(|&id| self.release(id));
                let old = self.sc.links[k].route.clone().expect("routed");
                let now = self.alone(k, best);
                if now < best - 0.01 {
                    match self.relabel(&own) {
                        Some(s) => {
                            spots = s;
                            best = now;
                        }
                        None => {
                            self.lift(k);
                            self.lay(k, old);
                        }
                    }
                }
                for (&id, s) in own.iter().zip(spots) {
                    self.sc.links[k].labels[id.1].placed = Some(s);
                    self.keep(id, s.rect);
                }
            }
            if best > before - 0.01 {
                break;
            }
        }
    }

    /// New spots for the labels of one link, all others being held.
    fn relabel(&self, own: &[Id]) -> Option<Vec<Spot>> {
        if own.is_empty() {
            return Some(vec![]);
        }
        let (fixed, lines) = (self.solid_and_heads(), self.lines());
        let mut taken: Vec<Rect> = self.kept.iter().map(|k| k.1).collect();
        own.iter()
            .map(|&id| {
                let s = self.candidates(id, &fixed, &lines).into_iter().find(|s| fits(s, &taken))?;
                taken.push(s.rect);
                Some(s)
            })
            .collect()
    }

    /// Free spots beside the arrow, best first: near the middle (or the end), away from other lines.
    fn candidates(&self, id: Id, fixed: &[Rect], lines: &[Seg]) -> Vec<Spot> {
        let l = self.label(id);
        let r = self.sc.links[id.0].route.as_ref().expect("routed");
        let (w, h, gap) = (l.rect.w(), l.rect.h(), 3.0);
        let mine = r.segs();
        let mut out = vec![];
        let mut run = 0.0;
        for s in &mine {
            let len = s.len();
            for i in 0..=(len / 4.0) as usize {
                let t = i as f64 * 4.0;
                let p = pt(s.a.x + (s.b.x - s.a.x) * t / len, s.a.y + (s.b.y - s.a.y) * t / len);
                let pos = run + t;
                let cost = match l.place {
                    Place::Middle => (pos - r.len / 2.0).abs() * 0.5,
                    Place::Start => pos,
                    Place::End => r.len - pos,
                };
                if l.place != Place::Middle && cost > 80.0 {
                    continue;
                }
                let (hor, ver) = ((s.a.y - s.b.y).abs() < EPS, (s.a.x - s.b.x).abs() < EPS);
                let mut spots = vec![];
                let mut add = |x: f64, y: f64| spots.push(rect(x, y, x + w, y + h));
                if hor {
                    let shifts: &[f64] = if l.place == Place::Middle { &[0.5] } else { &[0.0, 0.5, 1.0] };
                    for f in shifts {
                        add(p.x - w * f, p.y - gap - h);
                        add(p.x - w * f, p.y + gap);
                    }
                } else if ver {
                    add(p.x + gap, p.y - h / 2.0);
                    add(p.x - gap - w, p.y - h / 2.0);
                } else {
                    for (x, y) in [(p.x - gap - w, p.y - gap - h), (p.x - gap - w, p.y + gap), (p.x + gap, p.y - gap - h), (p.x + gap, p.y + gap)] {
                        add(x, y);
                    }
                }
                for b in spots {
                    let m = b.grow(1.5);
                    if fixed.iter().any(|f| m.hits(f)) || lines.iter().any(|z| m.cut_by(z.a, z.b)) {
                        continue;
                    }
                    let wide = b.grow(7.0);
                    let close = lines.iter().filter(|z| wide.cut_by(z.a, z.b) && !mine.contains(z)).count();
                    let sb = s.bbox();
                    let overhang = hor && (p.x - w / 2.0 < sb.x1 - 4.0 || p.x + w / 2.0 > sb.x2 + 4.0);
                    let cost = cost + 25.0 * close as f64 + if overhang { 15.0 } else { 0.0 };
                    out.push(Spot { rect: b, dir: s.angle(), cost });
                }
            }
            run += len;
        }
        out.sort_by(|a, b| a.cost.total_cmp(&b.cost));
        out
    }

    /// Independent of the grid: looks only at the final geometry. Empty when every rule holds.
    pub fn verify(&self) -> Vec<String> {
        let mut err = vec![];
        let min_gap = self.cfg.pitch * if self.cfg.octo { 0.7 } else { 1.0 } - 0.01;
        let links = &self.sc.links;
        let segs: Vec<Vec<Seg>> = links.iter().map(|k| k.route.as_ref().expect("routed").segs()).collect();
        let heads: Vec<[Rect; 2]> = (0..links.len()).map(|k| self.heads(k)).collect();
        for (x, k) in links.iter().enumerate() {
            let cut = |r: &Rect, i: usize| segs[i].iter().any(|s| r.cut_by(s.a, s.b));
            for (i, n) in self.sc.nodes.iter().enumerate() {
                if n.cluster {
                    if self.cfg.avoid_packages && !self.related(x, i) && cut(&n.rect, x) {
                        err.push(format!("{} traverse le package {}", k.name, n.name));
                    }
                    continue;
                }
                for (j, s) in segs[x].iter().enumerate() {
                    let own = (i == k.a && j == 0) || (i == k.b && j == segs[x].len() - 1);
                    if !own && n.rect.grow(3.0).cut_by(s.a, s.b) {
                        err.push(format!("{} touche {}", k.name, n.name));
                    }
                }
            }
            if self.sc.texts.iter().any(|t| cut(t, x)) {
                err.push(format!("{} traverse un titre", k.name));
            }
            if segs[x].iter().any(|s| self.sc.frames.iter().any(|f| s.follows(f, 2.5))) {
                err.push(format!("{} longe un cadre", k.name));
            }
            for (y, m) in links.iter().enumerate().skip(x + 1) {
                let both = format!("{} / {}", k.name, m.name);
                for s in &segs[x] {
                    for t in &segs[y] {
                        if s.follows(t, min_gap) {
                            err.push(format!("flèches superposées : {both}"));
                        }
                        if s.crosses(t) {
                            let dot = (s.b.x - s.a.x) * (t.b.x - t.a.x) + (s.b.y - s.a.y) * (t.b.y - t.a.y);
                            if dot.abs() / s.len() / t.len() > 0.02 {
                                err.push(format!("croisement de biais : {both}"));
                            }
                        } else if s.gap(t) < 3.0 {
                            err.push(format!("flèches qui se touchent : {both}"));
                        }
                    }
                }
                if heads[x].iter().any(|h| cut(h, y) || heads[y].iter().any(|g| h.hits(g))) || heads[y].iter().any(|h| cut(h, x)) {
                    err.push(format!("pointe recouverte : {both}"));
                }
            }
            for (i, l) in k.labels.iter().enumerate() {
                let r = l.placed.expect("placed").rect;
                if self.solid().iter().chain(heads.iter().flatten()).any(|b| b.hits(&r)) {
                    err.push(format!("étiquette de {} sur un autre objet", k.name));
                }
                for (y, m) in links.iter().enumerate() {
                    if cut(&r, y) {
                        err.push(format!("étiquette de {} traversée par {}", k.name, m.name));
                    }
                    if m.labels.iter().enumerate().any(|(j, o)| (x, i) < (y, j) && o.placed.expect("placed").rect.hits(&r)) {
                        err.push(format!("étiquettes superposées : {} / {}", k.name, m.name));
                    }
                }
            }
        }
        err
    }
}

fn fits(s: &Spot, taken: &[Rect]) -> bool {
    !taken.iter().any(|t| t.grow(LABEL_GAP).hits(&s.rect))
}

/// One spot per label without overlap: greedy with ejection. `Err` gives a label that does not fit.
fn assign(ids: &[Id], cands: &[Vec<Spot>]) -> Result<Vec<Spot>, usize> {
    let mut order: Vec<usize> = (0..ids.len()).collect();
    order.sort_by_key(|&i| cands[i].len());
    let mut queue: VecDeque<usize> = order.into();
    let mut placed: Vec<Option<Spot>> = vec![None; ids.len()];
    let mut seed = 0x9E37_79B9_7F4A_7C15u64; // xorshift: fixed seed, reproducible output
    let mut guard = 0;
    while let Some(i) = queue.pop_front() {
        guard += 1;
        if guard > 2000 + ids.len() {
            return Err(i);
        }
        let taken: Vec<Rect> = placed.iter().flatten().map(|s| s.rect).collect();
        let pick = cands[i].iter().find(|s| fits(s, &taken)).copied().unwrap_or_else(|| {
            seed ^= seed << 13;
            seed ^= seed >> 7;
            seed ^= seed << 17;
            cands[i][(seed % cands[i].len() as u64) as usize]
        });
        for (j, p) in placed.iter_mut().enumerate() {
            if p.is_some_and(|p| p.rect.grow(LABEL_GAP).hits(&pick.rect)) {
                *p = None;
                queue.push_back(j);
            }
        }
        placed[i] = Some(pick);
    }
    Ok(placed.into_iter().map(|p| p.expect("queue is empty")).collect())
}
