# How to edit and preview PlantUML diagrams

## The live-preview script: `~/bin/plantuml` (WSL)

```bash
plantuml diagrams/launch-sequence.puml   # edit with live preview
plantuml                                 # no file: opens PlantUML's own GUI
```

What it does:
1. Renders `<name>.png` next to the `.puml` (PlantUML jar `~/bin/libs/plantuml-1.2025.7.jar`, `/usr/bin/java`).
2. Starts a background loop that checks the file every 0.5 s and re-renders when it changes.
3. Opens the PNG in `feh`, which reloads every second (falls back to `eog` if feh is missing).
4. Opens the `.puml` in `gvim` and waits. **Quit gvim** to stop the watcher and viewer.

Limitations:
- Assumes the output is `<basename>.png`. Keep **one diagram per file**, with no
  name after `@startuml`. Otherwise PlantUML writes `name.png` or `file_001.png`
  and the viewer shows a stale or missing image.
- If you Ctrl-C the script instead of quitting gvim, the watcher loop keeps
  running. Clean up with `pkill -f plantuml-1.2025.7.jar` and kill the
  leftover `bash` loop, or just close the terminal.
- PNG only. For SVG, render manually (below).

Dependencies (present as of 2026-11-29): Java 21, Graphviz `dot`, feh, gvim, and
a WSLg display.

## Rendering without the script

```bash
java -jar ~/bin/libs/plantuml-1.2025.7.jar -tsvg diagrams/*.puml   # SVG
java -jar ~/bin/libs/plantuml-1.2025.7.jar -tpng diagrams/*.puml   # PNG
java -jar ~/bin/libs/plantuml-1.2025.7.jar -checkonly diagrams/*.puml  # syntax check only
```

## Diagram types we use (PlantUML keyword)

| Diagram | Starts with | Notes |
|---|---|---|
| Class | `class`, `-->`, `<|--` | Types and their relationships |
| Object | `object`, `map` | Instances after boot; who holds a reference to whom |
| Sequence | `participant`, `->`, `group`, `loop`, `alt` | Calls over time; we mark scheduler ticks with `== tick N ==` |
| Timing | `robust`, `concise`, `@0`, `@+20` | Signal values over time. **Mermaid has no equivalent** |
| State | `state`, `[*] -->` | Command lifecycle |

Reference: https://plantuml.com/ (each diagram type has its own page).

## Line style

PlantUML draws curved lines by default. For straight right-angle lines, add
near the top of the file:

```
skinparam linetype ortho
skinparam nodesep 90    ' more horizontal space between boxes
skinparam ranksep 80    ' more vertical space between rows
```

Works well for small diagrams. On large ones, straight lines can cross more and
labels can land on top of lines; keep labels short (e.g. just "①") and move
longer text into the boxes or the legend.

## Timing diagrams: what worked (2026-11-29)

For motor voltages, use **`analog`** rows: they draw real values to scale.

```
scale 500 as 160 pixels          ' 500 time units (ms) = 160 px wide
hide time-axis                   ' see "helper points" below
analog "Feeder volts" between -12 and 12 as feeder
feeder ticks num on multiple 6
@480
feeder is 0                      ' helper point: old value, one tick before the change
@500
feeder is -6                     ' the change
highlight 500 to 1500 #E8F1FB : spin-up
```

- Analog joins points with straight lines, so add a **helper point one tick
  before each change** at the old value, or you get a slow ramp.
- The time axis labels every point, helpers included, so hide it and label
  periods with `highlight a to b : text`.
- **Notes can't be attached to analog rows** (PlantUML throws
  `UnsupportedOperationException`); put explanations in the `legend`.
- `robust` rows (named levels) can't take quoted multi-word names in a `has`
  list (`f has "+9 V" as F9` is a syntax error; only plain IDs like `F9`
  work). Without `has`, levels stack in order of first appearance, which
  can draw them in the wrong order. Fine for named states, poor for voltages.
- `binary` (high/low) and `concise` (labeled segments) rows work as expected.
- Thicker analog lines: `<style> timingDiagram { analog { LineThickness 2.5 } } </style>`.
