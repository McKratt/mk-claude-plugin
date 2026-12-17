use anyhow::{bail, Context, Result};
use clap::{Parser, ValueEnum};
use plantroute::{plantuml::PlantUml, solve, Config, Engine, Solution};
use regex::Regex;
use std::io::{Read, Write};
use std::path::{Path, PathBuf};
use std::process::ExitCode;

/// Redessine les flèches d'un diagramme PlantUML : jamais superposées, jamais à travers un autre objet,
/// et aussi courtes que possible.
///
/// PlantUML place et dessine les boîtes ; plantroute recalcule toutes les flèches, puis contrôle le résultat.
/// Si une règle ne peut pas être tenue, aucun fichier n'est écrit et le code de sortie vaut 1.
#[derive(Parser)]
#[command(name = "plantroute", version)]
struct Cli {
    /// Fichiers .puml, ou « - » pour lire l'entrée standard et écrire le SVG sur la sortie standard
    #[arg(required = true, value_name = "FICHIER")]
    files: Vec<PathBuf>,

    /// Dossier de sortie [défaut : à côté du source]
    #[arg(short, long, value_name = "DOSSIER")]
    out: Option<PathBuf>,

    /// Forme des flèches
    #[arg(short, long, value_enum, default_value_t = Style::Ortho)]
    style: Style,

    /// Moteur qui place les boîtes
    #[arg(short, long, value_enum, default_value_t = EngineArg::File)]
    engine: EngineArg,

    /// plantuml.jar ou commande plantuml [défaut : $PLANTUML_JAR, ./plantuml.jar, puis le PATH]
    #[arg(short, long, value_name = "CHEMIN")]
    plantuml: Option<PathBuf>,

    /// Autorise les flèches à traverser les packages qui ne les concernent pas
    #[arg(long)]
    through_packages: bool,

    /// Distance minimale entre flèches parallèles, en px (6 au moins)
    #[arg(long, value_name = "PX", default_value_t = 10.0)]
    pitch: f64,

    /// Allongement accepté pour éviter un coude, en px (0 = longueur pure)
    #[arg(long, value_name = "PX", default_value_t = 4.0)]
    bend: f64,

    /// Allongement accepté pour éviter un croisement, en px (0 = longueur pure)
    #[arg(long, value_name = "PX", default_value_t = 12.0)]
    crossing: f64,

    /// Durée de la recherche d'améliorations, en secondes (le reste du calcul n'est pas limité)
    #[arg(long, value_name = "S", default_value_t = 10.0)]
    effort: f64,

    /// Affiche les essais infructueux
    #[arg(short, long)]
    verbose: bool,
}

#[derive(Clone, Copy, ValueEnum)]
enum Style {
    /// Angles droits
    Ortho,
    /// Segments à 45° autorisés : plus court
    Octo,
}

#[derive(Clone, Copy, ValueEnum)]
enum EngineArg {
    /// Celui que demande le fichier
    File,
    /// Graphviz
    Dot,
    /// Intégré à PlantUML : pas de Graphviz à installer
    Smetana,
}

fn main() -> ExitCode {
    let cli = Cli::parse();
    match run(&cli) {
        Ok(true) => ExitCode::SUCCESS,
        Ok(false) => ExitCode::from(1),
        Err(e) => {
            eprintln!("Erreur : {e:#}");
            ExitCode::from(2)
        }
    }
}

fn run(cli: &Cli) -> Result<bool> {
    for (name, v, min) in [("pitch", cli.pitch, 6.0), ("bend", cli.bend, 0.0), ("crossing", cli.crossing, 0.0), ("effort", cli.effort, 0.0)] {
        if !(min..=10_000.0).contains(&v) {
            bail!("--{name} doit être compris entre {min} et 10000");
        }
    }
    let cfg = Config {
        octo: matches!(cli.style, Style::Octo),
        avoid_packages: !cli.through_packages,
        pitch: cli.pitch,
        bend: cli.bend,
        crossing: cli.crossing,
        effort: cli.effort,
    };
    let engine = match cli.engine {
        EngineArg::File => Engine::File,
        EngineArg::Dot => Engine::Dot,
        EngineArg::Smetana => Engine::Smetana,
    };
    let puml = PlantUml::locate(cli.plantuml.as_deref()).map_err(anyhow::Error::msg)?;
    let log = |m: String| {
        if cli.verbose {
            eprintln!("  essai {m}");
        }
    };
    let mut ok = true;
    for file in &cli.files {
        let piped = file.as_os_str() == "-";
        let (text, dir, base) = if piped {
            let mut s = String::new();
            std::io::stdin().read_to_string(&mut s).context("entrée standard")?;
            (s, PathBuf::from("."), "diagramme".to_string())
        } else {
            let s = std::fs::read_to_string(file).with_context(|| file.display().to_string())?;
            let dir = file.parent().filter(|p| !p.as_os_str().is_empty()).unwrap_or(Path::new("."));
            (s, dir.to_path_buf(), file.file_stem().unwrap_or_default().to_string_lossy().into_owned())
        };
        let blocks = blocks(&text.replace("\r\n", "\n"), &base);
        if blocks.is_empty() {
            bail!("{} : aucun bloc @startuml", file.display());
        }
        for (name, src) in blocks {
            match solve(&src, &dir, &puml, engine, &cfg, &log) {
                Err(e) => {
                    ok = false;
                    eprintln!("{name} : ÉCHEC, rien n'est écrit. {}", e.message());
                }
                Ok(s) if piped => {
                    std::io::stdout().write_all(s.svg.as_bytes())?;
                    eprintln!("{name} : {}", report(&s));
                    s.warnings.iter().for_each(|w| eprintln!("  attention : {w}"));
                }
                Ok(s) => {
                    let out = cli.out.as_deref().unwrap_or(&dir);
                    std::fs::create_dir_all(out).with_context(|| out.display().to_string())?;
                    let path = out.join(format!("{name}.routed.svg"));
                    std::fs::write(&path, &s.svg).with_context(|| path.display().to_string())?;
                    println!("{name} : {}\n  -> {}", report(&s), path.display());
                    s.warnings.iter().for_each(|w| eprintln!("  attention : {w}"));
                }
            }
        }
    }
    Ok(ok)
}

/// The diagrams of a file, named like PlantUML does: `@startuml name`, else file, file_001, ...
fn blocks(text: &str, base: &str) -> Vec<(String, String)> {
    let block = Regex::new(r"(?ms)^[ \t]*@startuml\b([^\n]*)\n.*?^[ \t]*@enduml").expect("valid");
    let unsafe_chars = Regex::new(r"[^\p{L}\p{N}._ -]").expect("valid");
    block
        .captures_iter(text)
        .enumerate()
        .map(|(i, c)| {
            let given = unsafe_chars.replace_all(c[1].trim(), "_").into_owned();
            let name = match (given.is_empty(), i) {
                (false, _) => given,
                (true, 0) => base.to_string(),
                (true, _) => format!("{base}_{i:03}"),
            };
            (name, c[0].to_string())
        })
        .collect()
}

fn report(s: &Solution) -> String {
    let mut t = format!(
        "{} flèches, 0 superposition, 0 collision, {} croisements à 90°, longueur {:.0} px (plancher {:.0}, +{:.1} %)",
        s.arrows,
        s.crossings,
        s.length,
        s.floor,
        (s.length / s.floor - 1.0) * 100.0
    );
    if s.spacing.0 > 0 {
        t += &format!(", boîtes écartées (nodesep {}, ranksep {})", s.spacing.0, s.spacing.1);
    }
    t
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn names_blocks_like_plantuml() {
        let b = blocks("@startuml vue\nA->B\n@enduml\n@startuml\nC->D\n@enduml\n", "f");
        assert_eq!(b.iter().map(|x| x.0.as_str()).collect::<Vec<_>>(), ["vue", "f_001"]);
        assert!(b[1].1.starts_with("@startuml\nC->D") && b[1].1.ends_with("@enduml"));
    }

    #[test]
    fn cli_definition_is_valid() {
        use clap::CommandFactory;
        Cli::command().debug_assert();
    }
}
