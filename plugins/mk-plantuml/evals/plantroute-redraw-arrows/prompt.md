---
tags: [plantroute]
plugins: [../../../mk-plantuml]
max_turns: 10
timeout_seconds: 300
allowed_tools: [Skill, Bash, Read, Glob, Grep]
---

The arrows of my PlantUML class diagram `docs/domain.puml` overlap and run through the boxes. Redraw them with
plantroute, with 45-degree segments allowed and the output in `build/`. If the tool cannot run here (no Rust, no Java,
no PlantUML), say what is missing and give the exact command you would run; do not edit the `.puml` file and do not
draw the arrows yourself.
