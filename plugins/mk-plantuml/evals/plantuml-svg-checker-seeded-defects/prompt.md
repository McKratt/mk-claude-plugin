---
tags: [plantuml-svg-checker]
plugins: [../../../mk-plantuml]
max_turns: 25
timeout_seconds: 600
allowed_tools: [Agent, Read, Glob, Grep, Bash]
---

The SVG files in `diagrams/` were just generated from PlantUML diagrams (the `*.routed.svg` ones by `plantroute`).
Have the `plantuml-svg-checker` agent verify all three. Do not fix or regenerate anything. Answer with the agent's
verdict for each file, its errors and warnings, and what it could not verify.
