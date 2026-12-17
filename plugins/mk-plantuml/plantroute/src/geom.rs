//! Plane geometry and flattening of the SVG primitives PlantUML emits.

pub const EPS: f64 = 1e-6;

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Pt {
    pub x: f64,
    pub y: f64,
}

pub fn pt(x: f64, y: f64) -> Pt {
    Pt { x, y }
}

impl Pt {
    pub fn plus(self, dx: f64, dy: f64) -> Pt {
        pt(self.x + dx, self.y + dy)
    }
    pub fn dist(self, o: Pt) -> f64 {
        (self.x - o.x).hypot(self.y - o.y)
    }
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Rect {
    pub x1: f64,
    pub y1: f64,
    pub x2: f64,
    pub y2: f64,
}

pub fn rect(x1: f64, y1: f64, x2: f64, y2: f64) -> Rect {
    Rect { x1, y1, x2, y2 }
}

impl Rect {
    pub fn w(&self) -> f64 {
        self.x2 - self.x1
    }
    pub fn h(&self) -> f64 {
        self.y2 - self.y1
    }
    pub fn center(&self) -> Pt {
        pt((self.x1 + self.x2) / 2.0, (self.y1 + self.y2) / 2.0)
    }
    pub fn grow(&self, m: f64) -> Rect {
        rect(self.x1 - m, self.y1 - m, self.x2 + m, self.y2 + m)
    }
    pub fn union(&self, o: Rect) -> Rect {
        rect(self.x1.min(o.x1), self.y1.min(o.y1), self.x2.max(o.x2), self.y2.max(o.y2))
    }
    pub fn hits(&self, o: &Rect) -> bool {
        self.x1 < o.x2 - EPS && o.x1 < self.x2 - EPS && self.y1 < o.y2 - EPS && o.y1 < self.y2 - EPS
    }
    pub fn has(&self, p: Pt) -> bool {
        p.x > self.x1 + EPS && p.x < self.x2 - EPS && p.y > self.y1 + EPS && p.y < self.y2 - EPS
    }
    pub fn encloses(&self, o: &Rect) -> bool {
        self.x1 <= o.x1 + 1.0 && self.y1 <= o.y1 + 1.0 && self.x2 >= o.x2 - 1.0 && self.y2 >= o.y2 - 1.0
    }
    pub fn dist(&self, p: Pt) -> f64 {
        let dx = (self.x1 - p.x).max(p.x - self.x2).max(0.0);
        let dy = (self.y1 - p.y).max(p.y - self.y2).max(0.0);
        dx.hypot(dy)
    }
    /// Does the open segment a-b enter the interior? (Liang-Barsky)
    pub fn cut_by(&self, a: Pt, b: Pt) -> bool {
        let (mut t0, mut t1) = (0.0f64, 1.0f64);
        let (dx, dy) = (b.x - a.x, b.y - a.y);
        let sides = [
            (-dx, a.x - self.x1 - EPS),
            (dx, self.x2 - EPS - a.x),
            (-dy, a.y - self.y1 - EPS),
            (dy, self.y2 - EPS - a.y),
        ];
        for (p, q) in sides {
            if p.abs() < 1e-12 {
                if q <= 0.0 {
                    return false;
                }
            } else if p < 0.0 {
                t0 = t0.max(q / p);
            } else {
                t1 = t1.min(q / p);
            }
        }
        t0 < t1
    }
    pub fn sides(&self) -> [Seg; 4] {
        let (p, q) = (pt(self.x1, self.y1), pt(self.x2, self.y1));
        let (r, s) = (pt(self.x2, self.y2), pt(self.x1, self.y2));
        [seg(p, q), seg(q, r), seg(r, s), seg(s, p)]
    }
}

#[derive(Clone, Copy, Debug, PartialEq)]
pub struct Seg {
    pub a: Pt,
    pub b: Pt,
}

pub fn seg(a: Pt, b: Pt) -> Seg {
    Seg { a, b }
}

impl Seg {
    pub fn len(&self) -> f64 {
        self.a.dist(self.b)
    }
    pub fn bbox(&self) -> Rect {
        rect(self.a.x.min(self.b.x), self.a.y.min(self.b.y), self.a.x.max(self.b.x), self.a.y.max(self.b.y))
    }
    pub fn angle(&self) -> f64 {
        (self.b.y - self.a.y).atan2(self.b.x - self.a.x)
    }
    pub fn dist(&self, p: Pt) -> f64 {
        let (dx, dy) = (self.b.x - self.a.x, self.b.y - self.a.y);
        let l2 = dx * dx + dy * dy;
        let t = if l2 == 0.0 { 0.0 } else { (((p.x - self.a.x) * dx + (p.y - self.a.y) * dy) / l2).clamp(0.0, 1.0) };
        p.dist(pt(self.a.x + t * dx, self.a.y + t * dy))
    }
    fn side(&self, p: Pt) -> f64 {
        (self.b.x - self.a.x) * (p.y - self.a.y) - (self.b.y - self.a.y) * (p.x - self.a.x)
    }
    /// Proper crossing: each segment passes strictly through the other.
    pub fn crosses(&self, t: &Seg) -> bool {
        self.side(t.a) * self.side(t.b) < 0.0 && t.side(self.a) * t.side(self.b) < 0.0
    }
    /// Distance between two segments that do not cross.
    pub fn gap(&self, t: &Seg) -> f64 {
        t.dist(self.a).min(t.dist(self.b)).min(self.dist(t.a)).min(self.dist(t.b))
    }
    /// Do the two segments run side by side, closer than `gap`, over a visible length?
    pub fn follows(&self, t: &Seg, gap: f64) -> bool {
        let (l, m) = (self.len(), t.len());
        if l < EPS || m < EPS {
            return false;
        }
        let (ux, uy) = ((self.b.x - self.a.x) / l, (self.b.y - self.a.y) / l);
        if (ux * (t.b.y - t.a.y) - uy * (t.b.x - t.a.x)).abs() / m > 0.02
            || (ux * (t.a.y - self.a.y) - uy * (t.a.x - self.a.x)).abs() >= gap - EPS
        {
            return false;
        }
        let p = ux * (t.a.x - self.a.x) + uy * (t.a.y - self.a.y);
        let q = ux * (t.b.x - self.a.x) + uy * (t.b.y - self.a.y);
        l.min(p.max(q)) - p.min(q).max(0.0) > 0.5
    }
}

pub fn bbox(segs: &[Seg]) -> Option<Rect> {
    segs.iter().map(Seg::bbox).reduce(|a, b| a.union(b))
}

/// Closed or open polyline through the given points.
pub fn polyline(points: &[Pt], closed: bool) -> Vec<Seg> {
    let mut out: Vec<Seg> = points.windows(2).map(|w| seg(w[0], w[1])).collect();
    if closed && points.len() > 1 {
        out.push(seg(points[points.len() - 1], points[0]));
    }
    out
}

pub fn ellipse(c: Pt, rx: f64, ry: f64) -> Vec<Seg> {
    let p: Vec<Pt> = (0..48)
        .map(|i| {
            let t = std::f64::consts::TAU * i as f64 / 48.0;
            pt(c.x + rx * t.cos(), c.y + ry * t.sin())
        })
        .collect();
    polyline(&p, true)
}

enum Tok {
    Cmd(char),
    Num(f64),
}

fn tokens(d: &str) -> Vec<Tok> {
    let b = d.as_bytes();
    let mut out = vec![];
    let mut i = 0;
    while i < b.len() {
        let c = b[i] as char;
        if c.is_ascii_alphabetic() {
            out.push(Tok::Cmd(c));
            i += 1;
        } else if c.is_ascii_digit() || matches!(c, '-' | '+' | '.') {
            let s = i;
            i += 1;
            let mut dot = c == '.';
            while i < b.len() {
                match b[i] {
                    b'0'..=b'9' => {}
                    b'.' if !dot => dot = true,
                    b'e' | b'E' => {
                        if matches!(b.get(i + 1), Some(b'-' | b'+')) {
                            i += 1;
                        }
                    }
                    _ => break,
                }
                i += 1;
            }
            out.extend(d[s..i].parse().ok().map(Tok::Num));
        } else {
            i += 1;
        }
    }
    out
}

/// Turns SVG path data into straight segments.
pub fn flatten(d: &str) -> Vec<Seg> {
    let tk = tokens(d);
    let mut out = vec![];
    let (mut cur, mut start) = (pt(0.0, 0.0), pt(0.0, 0.0));
    let mut c = 'M';
    let mut i = 0;
    while i < tk.len() {
        if let Tok::Cmd(k) = tk[i] {
            c = k;
            i += 1;
        }
        let rel = c.is_ascii_lowercase();
        let u = c.to_ascii_uppercase();
        if u == 'Z' {
            out.push(seg(cur, start));
            cur = start;
            continue;
        }
        let n = match u {
            'H' | 'V' => 1,
            'C' => 6,
            'Q' | 'S' => 4,
            'A' => 7,
            _ => 2,
        };
        let mut a = Vec::with_capacity(n);
        while a.len() < n {
            match tk.get(i) {
                Some(Tok::Num(v)) => a.push(*v),
                _ => return out, // malformed: keep what was understood
            }
            i += 1;
        }
        if rel {
            for (k, v) in a.iter_mut().enumerate() {
                *v += match u {
                    'H' => cur.x,
                    'V' => cur.y,
                    'A' if k == 5 => cur.x,
                    'A' if k == 6 => cur.y,
                    'A' => 0.0,
                    _ if k % 2 == 0 => cur.x,
                    _ => cur.y,
                };
            }
        }
        let to = match u {
            'H' => pt(a[0], cur.y),
            'V' => pt(cur.x, a[0]),
            _ => pt(a[n - 2], a[n - 1]),
        };
        match u {
            'M' => {
                start = to;
                c = if rel { 'l' } else { 'L' };
            }
            'C' | 'Q' | 'S' => {
                let c1 = pt(a[0], a[1]);
                let mut prev = cur;
                for k in 1..=16 {
                    let t = k as f64 / 16.0;
                    let s = 1.0 - t;
                    let mix = |p: f64, q: f64, r: f64, z: f64| {
                        if u == 'C' {
                            s * s * s * p + 3.0 * s * s * t * q + 3.0 * s * t * t * r + t * t * t * z
                        } else {
                            s * s * p + 2.0 * s * t * q + t * t * z
                        }
                    };
                    let c2 = if u == 'C' { pt(a[2], a[3]) } else { c1 };
                    let q = pt(mix(cur.x, c1.x, c2.x, to.x), mix(cur.y, c1.y, c2.y, to.y));
                    out.push(seg(prev, q));
                    prev = q;
                }
            }
            'A' => arc(&mut out, cur, &a, to),
            _ => out.push(seg(cur, to)),
        }
        cur = to;
    }
    out
}

fn arc(out: &mut Vec<Seg>, from: Pt, a: &[f64], to: Pt) {
    let (mut rx, mut ry) = (a[0].abs(), a[1].abs());
    if rx < EPS || ry < EPS || from.dist(to) < EPS {
        out.push(seg(from, to));
        return;
    }
    let (si, co) = a[2].to_radians().sin_cos();
    let (dx, dy) = ((from.x - to.x) / 2.0, (from.y - to.y) / 2.0);
    let (xp, yp) = (co * dx + si * dy, -si * dx + co * dy);
    let l = (xp / rx).powi(2) + (yp / ry).powi(2);
    if l > 1.0 {
        rx *= l.sqrt();
        ry *= l.sqrt();
    }
    let den = (rx * yp).powi(2) + (ry * xp).powi(2);
    let mut k = ((((rx * ry).powi(2) - den) / den).max(0.0)).sqrt();
    if (a[3] != 0.0) == (a[4] != 0.0) {
        k = -k;
    }
    let (cxp, cyp) = (k * rx * yp / ry, -k * ry * xp / rx);
    let (cx, cy) = (co * cxp - si * cyp + (from.x + to.x) / 2.0, si * cxp + co * cyp + (from.y + to.y) / 2.0);
    let t0 = ((yp - cyp) / ry).atan2((xp - cxp) / rx);
    let mut dt = ((-yp - cyp) / ry).atan2((-xp - cxp) / rx) - t0;
    if a[4] != 0.0 && dt < 0.0 {
        dt += std::f64::consts::TAU;
    } else if a[4] == 0.0 && dt > 0.0 {
        dt -= std::f64::consts::TAU;
    }
    let mut prev = from;
    for i in 1..=8 {
        let (s, c) = (t0 + dt * i as f64 / 8.0).sin_cos();
        let (ex, ey) = (rx * c, ry * s);
        let q = if i == 8 { to } else { pt(cx + co * ex - si * ey, cy + si * ex + co * ey) };
        out.push(seg(prev, q));
        prev = q;
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn flattens_absolute_relative_and_arcs() {
        assert_eq!(flatten("M0,0 L10,0 l0,5 H2 v-1").len(), 4);
        let b = bbox(&flatten("M0,0 A5,5 0 0 1 10,0")).unwrap();
        assert!((b.y1 + 5.0).abs() < 0.1 && b.y2.abs() < 1e-9, "{b:?}");
        assert_eq!(flatten("M0,0 C0,0 5,5 10,0").last().unwrap().b, pt(10.0, 0.0));
    }

    #[test]
    fn detects_shared_and_crossing_lines() {
        let h = seg(pt(0.0, 0.0), pt(100.0, 0.0));
        assert!(h.follows(&seg(pt(50.0, 2.0), pt(150.0, 2.0)), 5.0));
        assert!(!h.follows(&seg(pt(50.0, 9.0), pt(150.0, 9.0)), 5.0));
        assert!(!h.follows(&seg(pt(100.0, 0.0), pt(150.0, 0.0)), 5.0));
        assert!(h.crosses(&seg(pt(50.0, -5.0), pt(50.0, 5.0))));
        assert!(!h.crosses(&seg(pt(50.0, 0.0), pt(50.0, 5.0))));
    }

    #[test]
    fn box_is_cut_only_through_its_interior() {
        let b = rect(0.0, 0.0, 10.0, 10.0);
        assert!(b.cut_by(pt(-5.0, 5.0), pt(15.0, 5.0)));
        assert!(!b.cut_by(pt(-5.0, 0.0), pt(15.0, 0.0)));
        assert!(b.cut_by(pt(-2.0, 4.0), pt(4.0, -2.0)));
    }
}
