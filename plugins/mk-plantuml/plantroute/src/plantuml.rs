//! Finding and running PlantUML, which places and draws the boxes.

use crate::{Engine, Failure};
use regex::Regex;
use std::io::Write;
use std::path::{Path, PathBuf};
use std::process::{Command, Stdio};
use std::sync::LazyLock;

/// How to start PlantUML on this machine.
#[derive(Clone, Debug)]
pub enum PlantUml {
    Jar(PathBuf),
    Command(PathBuf),
}

impl PlantUml {
    /// `--plantuml`, then `$PLANTUML_JAR`, then `plantuml.jar` in the current folder, then `plantuml` in the PATH.
    pub fn locate(asked: Option<&Path>) -> Result<PlantUml, String> {
        let of = |p: &Path| {
            let p = if p.components().count() > 1 || p.exists() { &std::path::absolute(p).unwrap_or_else(|_| p.into()) } else { p };
            if p.extension().is_some_and(|e| e.eq_ignore_ascii_case("jar")) {
                PlantUml::Jar(p.into())
            } else {
                PlantUml::Command(p.into())
            }
        };
        if let Some(p) = asked {
            return if p.exists() || p.components().count() == 1 { Ok(of(p)) } else { Err(format!("{} introuvable", p.display())) };
        }
        if let Some(p) = std::env::var_os("PLANTUML_JAR").map(PathBuf::from) {
            return if p.exists() { Ok(of(&p)) } else { Err(format!("PLANTUML_JAR : {} introuvable", p.display())) };
        }
        let local = Path::new("plantuml.jar");
        if local.exists() {
            return Ok(of(local));
        }
        let names: &[&str] = if cfg!(windows) { &["plantuml.exe", "plantuml.bat", "plantuml.cmd"] } else { &["plantuml"] };
        let path = std::env::var_os("PATH").unwrap_or_default();
        std::env::split_paths(&path)
            .flat_map(|d| names.iter().map(move |n| d.join(n)))
            .find(|p| p.is_file())
            .map(PlantUml::Command)
            .ok_or_else(|| "PlantUML introuvable. Indiquez-le avec --plantuml chemin/plantuml.jar ou la variable PLANTUML_JAR".into())
    }

    /// SVG of one diagram. `spacing` is (nodesep, ranksep), (0, 0) leaving the diagram's own values.
    pub fn svg(&self, src: &str, dir: &Path, engine: Engine, spacing: (u32, u32)) -> Result<String, Failure> {
        let fatal = |m: String| Failure::Fatal(m);
        let mut cmd = match self {
            PlantUml::Jar(j) => {
                let mut c = Command::new("java");
                c.arg("-Djava.awt.headless=true").arg("-jar").arg(j);
                c
            }
            PlantUml::Command(p) => Command::new(p),
        };
        cmd.args(["-tsvg", "-pipe", "-charset", "UTF-8"]).current_dir(dir);
        let mut child = cmd
            .stdin(Stdio::piped())
            .stdout(Stdio::piped())
            .stderr(Stdio::piped())
            .spawn()
            .map_err(|e| fatal(format!("impossible de lancer {:?} : {e}", cmd.get_program())))?;
        let input = prepare(src, engine, spacing);
        let mut stdin = child.stdin.take().expect("piped");
        let feed = std::thread::spawn(move || stdin.write_all(input.as_bytes()));
        let out = child.wait_with_output().map_err(|e| fatal(format!("PlantUML interrompu : {e}")))?;
        let _ = feed.join();
        let svg = String::from_utf8_lossy(&out.stdout).into_owned();
        if !out.status.success() || !svg.contains("<svg") {
            let err = String::from_utf8_lossy(&out.stderr);
            let mut msg: Vec<&str> = err.lines().filter(|l| !l.starts_with("Picked up") && !l.trim().is_empty()).take(4).collect();
            // syntax errors are only reported inside the picture
            static TEXT: LazyLock<Regex> = LazyLock::new(|| Regex::new(r">([^<>]*(?i:error|line \d|not supported|not recognized)[^<>]*)</text>").unwrap());
            msg.extend(TEXT.captures_iter(&svg).filter_map(|c| c.get(1)).map(|m| m.as_str()));
            if msg.is_empty() {
                msg.push("erreur de syntaxe probable");
            }
            return Err(fatal(format!("PlantUML refuse ce diagramme : {}", msg.join(" | "))));
        }
        Ok(svg)
    }
}

/// Extra directives go right before `@enduml`, so that line numbers in the SVG keep matching the original text.
fn prepare(src: &str, engine: Engine, spacing: (u32, u32)) -> String {
    static PRAGMA: LazyLock<Regex> = LazyLock::new(|| Regex::new(r"(?m)^[ \t]*!pragma[ \t]+layout\b.*$").unwrap());
    let mut extra = String::new();
    let mut src = src.to_string();
    if engine != Engine::File {
        src = PRAGMA.replace_all(&src, "' layout").into_owned();
        if engine == Engine::Smetana {
            extra += "!pragma layout smetana\n";
        }
    }
    if spacing.0 > 0 {
        extra += &format!("skinparam nodesep {}\nskinparam ranksep {}\n", spacing.0, spacing.1);
    }
    let end = src.rfind("@enduml").unwrap_or(src.len());
    src.insert_str(end, &extra);
    src.push('\n');
    src
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn directives_do_not_shift_lines() {
        let src = "@startuml\n!pragma layout smetana\nA --> B\n@enduml";
        let p = prepare("@startuml\n!pragma layout elk\nA --> B\n@enduml", Engine::Smetana, (50, 70));
        assert_eq!(p.lines().nth(2), Some("A --> B"));
        assert!(!p.contains("elk") && p.contains("!pragma layout smetana\nskinparam nodesep 50\nskinparam ranksep 70\n@enduml"));
        assert!(prepare(src, Engine::File, (0, 0)).contains("smetana"));
    }
}
