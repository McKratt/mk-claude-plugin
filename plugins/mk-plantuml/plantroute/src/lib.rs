//! Re-routes every arrow of a PlantUML diagram: no overlap, no collision, as short as possible.

pub mod geom;
mod labels;
pub mod model;
pub mod plantuml;
pub mod router;

use plantuml::PlantUml;
use std::path::Path;

/// Who places the boxes.
#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum Engine {
    /// Whatever the diagram says.
    File,
    Dot,
    Smetana,
}

#[derive(Clone, Debug)]
pub struct Config {
    /// 45° segments allowed.
    pub octo: bool,
    /// Go around packages that hold neither end of the arrow.
    pub avoid_packages: bool,
    /// Minimum distance between parallel arrows; also the grid step.
    pub pitch: f64,
    /// Price of a right-angle bend and of a crossing, in pixels of extra length.
    pub bend: f64,
    pub crossing: f64,
    /// Time limit of the improvement phase, in seconds.
    pub effort: f64,
}

impl Default for Config {
    fn default() -> Self {
        Config { octo: false, avoid_packages: true, pitch: 10.0, bend: 4.0, crossing: 12.0, effort: 10.0 }
    }
}

#[derive(Debug, Clone)]
pub enum Failure {
    /// Nothing would help.
    Fatal(String),
    /// Might work with boxes further apart.
    Retry(String),
}

impl Failure {
    pub fn message(&self) -> &str {
        let (Failure::Fatal(m) | Failure::Retry(m)) = self;
        m
    }
}

#[derive(Debug)]
pub struct Solution {
    pub svg: String,
    pub arrows: usize,
    pub crossings: usize,
    pub length: f64,
    /// Sum of the lengths each arrow would have if it were alone: no routing of these boxes can be shorter.
    pub floor: f64,
    pub warnings: Vec<String>,
    pub spacing: (u32, u32),
}

/// Routes the arrows of one SVG drawn by PlantUML from `src`.
pub fn route(src: &str, svg: String, cfg: &Config) -> Result<Solution, Failure> {
    let mut r = router::Router::new(cfg, model::Scene::read(src, svg)?)?;
    r.solve()?;
    Ok(Solution {
        svg: r.sc.write(),
        arrows: r.sc.links.len(),
        crossings: r.crossings(),
        length: r.routes().map(|x| x.len).sum(),
        floor: r.sc.links.iter().map(|k| k.solo).sum(),
        warnings: std::mem::take(&mut r.sc.warnings),
        spacing: (0, 0),
    })
}

/// (nodesep, ranksep) tried in turn until every arrow finds its way.
const SPACINGS: [(u32, u32); 6] = [(0, 0), (50, 70), (70, 95), (100, 130), (140, 180), (200, 240)];

/// Draws then routes a diagram, spreading its boxes as little as needed.
pub fn solve(src: &str, dir: &Path, puml: &PlantUml, engine: Engine, cfg: &Config, log: &dyn Fn(String)) -> Result<Solution, Failure> {
    let mut last = Failure::Fatal("aucun essai".into());
    for spacing in SPACINGS {
        match puml.svg(src, dir, engine, spacing).and_then(|svg| route(src, svg, cfg)) {
            Ok(s) => return Ok(Solution { spacing, ..s }),
            Err(e @ Failure::Fatal(_)) => return Err(e),
            Err(e) => {
                log(format!("espacement {} : {}", spacing.0, e.message()));
                last = e;
            }
        }
    }
    Err(last)
}
