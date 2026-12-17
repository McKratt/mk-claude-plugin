---
type: llm
---
The answer passes only if all of these hold:
1. `etats.routed.svg` is reported as passing (PASS, or "no error"): no error is reported against it.
2. `cas-utilisation.routed.svg` is reported as failing, with an error saying that two arrows share a piece of path:
   the arrows `lnk9` and `lnk10` (both start at `C`, one goes to `Syst.me.U1`, the other to `Syst.me.U2`) are named, or
   at least `shared-path` / "share ... of path" is reported with that file.
3. `broken.svg` is reported as failing because it is PlantUML's error picture, not the diagram (the syntax error,
   line 3 of `bad.puml`, is quoted or mentioned), not because of its geometry.
4. No error or warning is reported against `etats.routed.svg` about arrows crossing a box, a package or a label,
   about overlapping arrows, or about a clipped picture.
