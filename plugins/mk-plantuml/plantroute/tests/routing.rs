//! Routes real PlantUML output (no Java needed). `route` re-checks its own result and fails if a rule is broken.

use plantroute::{route, Config, Failure, Solution};
use std::collections::BTreeMap;

fn run(diagram: &str, svg: &str, cfg: &Config) -> Result<Solution, Failure> {
    let dir = env!("CARGO_MANIFEST_DIR");
    let src = std::fs::read_to_string(format!("{dir}/examples/{diagram}.puml")).unwrap();
    route(&src, std::fs::read_to_string(format!("{dir}/tests/fixtures/{svg}.svg")).unwrap(), cfg)
}

/// Every text of the drawing, with its number of occurrences.
fn texts(svg: &str) -> BTreeMap<String, usize> {
    let doc = roxmltree::Document::parse(svg).expect("well-formed");
    let mut m = BTreeMap::new();
    for t in doc.descendants().filter(|n| n.tag_name().name() == "text") {
        *m.entry(t.text().unwrap_or("").to_string()).or_default() += 1;
    }
    m
}

#[test]
fn routes_every_kind_of_diagram_in_both_styles() {
    for (name, arrows) in [("plateforme", 30), ("classes", 17), ("cas-utilisation", 11), ("etats", 11), ("classes-avancees", 11)] {
        for octo in [false, true] {
            let s = run(name, name, &Config { octo, ..Config::default() }).unwrap_or_else(|e| panic!("{name} : {}", e.message()));
            assert_eq!(s.arrows, arrows, "{name}");
            assert!(s.length >= s.floor - 1e-6 && s.length < s.floor * 1.15, "{name} : {} / {}", s.length, s.floor);
            let dir = env!("CARGO_MANIFEST_DIR");
            let before = std::fs::read_to_string(format!("{dir}/tests/fixtures/{name}.svg")).unwrap();
            assert_eq!(texts(&before), texts(&s.svg), "{name}");
        }
    }
}

#[test]
fn understands_smetana() {
    assert_eq!(run("classes", "classes.smetana", &Config::default()).unwrap().arrows, 17);
}

#[test]
fn diagonals_are_shorter() {
    let len = |octo| run("plateforme", "plateforme", &Config { octo, ..Config::default() }).unwrap().length;
    assert!(len(true) < len(false));
}

#[test]
fn asks_for_room_rather_than_breaking_a_rule() {
    let r = run("deploiement", "deploiement", &Config::default());
    assert!(matches!(r, Err(Failure::Retry(_))), "{:?}", r.map(|s| s.arrows));
}

#[test]
fn refuses_sequence_diagrams() {
    let svg = r#"<svg xmlns="http://www.w3.org/2000/svg"><g><g class="message"><line x1="0" y1="0" x2="9" y2="0"/></g></g></svg>"#;
    assert!(matches!(route("@startuml\nA -> B\n@enduml", svg.into(), &Config::default()), Err(Failure::Fatal(_))));
}
