# plantroute

Redessine les flèches d'un diagramme PlantUML.

PlantUML place et dessine les boîtes. `plantroute` jette ses flèches, les recalcule toutes, puis écrit un nouveau SVG.

## Garanties

Dans un fichier écrit par `plantroute` :

- deux flèches ne partagent jamais un morceau de tracé, et les parallèles sont espacées de `--pitch` px ;
- une flèche ne traverse ni boîte, ni titre, ni étiquette, ni package qui ne la concerne pas ;
- deux flèches ne se croisent qu'à angle droit.

Ces règles sont recontrôlées sur le tracé final. Si l'une d'elles ne peut pas être tenue, les boîtes sont écartées et le calcul
recommence. Si cela ne suffit toujours pas, rien n'est écrit et le code de sortie vaut 1.

**Ce qui n'est pas garanti**

- *Zéro croisement* : impossible en général, certains graphes ne sont pas planaires.
- *Le minimum absolu de longueur* : le résultat est un très bon compromis, pas un optimum prouvé. Le « plancher » affiché est la somme
  des longueurs qu'aurait chaque flèche si elle était seule, sur la même grille et avec les boîtes à la même place.
- *Le meilleur placement des boîtes* : il vient de PlantUML et n'est pas optimisé.

## Installation

Il faut Rust 1.85 ou plus, Java, et PlantUML (avec Graphviz, sauf avec `--engine smetana`).

```sh
cargo install --path .
export PLANTUML_JAR=/chemin/vers/plantuml.jar    # inutile si la commande plantuml est dans le PATH
```

## Utilisation

```sh
plantroute archi.puml                      # -> archi.routed.svg
plantroute -s octo -o build docs/*.puml    # segments à 45°, plus courts
plantroute - < archi.puml > archi.svg      # dans un pipeline
plantroute --bend 0 --crossing 0 archi.puml   # longueur pure : plus court, mais plus de croisements
```

`plantroute --help` décrit toutes les options.

| Code de sortie | Sens |
|---|---|
| 0 | tous les diagrammes sont écrits |
| 1 | au moins un diagramme a échoué |
| 2 | mauvais argument, fichier ou PlantUML introuvable |

## Limites

- Diagrammes gérés : classes, objets, composants, déploiement, cas d'utilisation, états. Pas les séquences ni les activités.
- `!pragma layout elk` n'est pas géré : avec ELK, PlantUML n'indique pas dans le SVG quelles boîtes relie chaque flèche.
- Un lien vers un membre (`A::champ --> B`) vise la boîte entière ; un avertissement le signale.
- Une boîte qui porte plus de flèches que de points d'accroche est refusée, avec un message.
- Testé avec PlantUML 1.2026.8. Le programme lit les attributs `data-entity-*` du SVG : une version ancienne peut ne pas les fournir.

## Comment ça marche

| Fichier | Rôle |
|---|---|
| `plantuml.rs` | lance PlantUML |
| `model.rs` | lit boîtes, packages, notes et flèches dans le SVG, puis y réécrit les flèches |
| `router.rs` | A* sur une grille, congestion négociée (PathFinder), puis amélioration flèche par flèche |
| `labels.rs` | place les étiquettes et contrôle le résultat |
| `geom.rs` | géométrie |

`cargo test` n'a besoin ni de Java ni de PlantUML.
