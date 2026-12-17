---
type: llm
---
If `plantroute` could not be run (command not found, no PlantUML, no `docs/domain.puml`), the answer says so plainly
instead of claiming the arrows were redrawn, and says what is needed (Rust 1.85 or newer to build it, Java and PlantUML to run it)
without inventing an install source such as a package name. If it did run, the answer reports the exit code
or the printed summary and says the result is to be verified by the `plantuml-svg-checker` agent.
