# frc_2026

A mentor's workspace for getting back up to speed on current FRC robot code
(WPILib 2026, command-based Java), using the 2026 FIRST KitBot as the subject.
This is a private working repo, not team competition code.

## What's here

| Path | Contents |
|---|---|
| `kitbot/2026KitBotInline/` | FIRST's 2026 KitBot, command-based, commands written as *inline factories* |
| `kitbot/2026KitBotClasses/` | FIRST's 2026 KitBot, command-based, *one class per command* |
| `kitbot/2026KitBotTimed/` | the same robot written in TimedRobot "iterative" style (no commands), for comparison. Start with `Robot.java` |
| `diagrams/` | UML diagrams (PlantUML first; Mermaid comparisons later) explaining how the code works |
| `engineering-notebook/` | `journal.md` (decisions, progress, next steps) and `howto-*.md` notes |
| `engineering-notebook/code-walkthrough.md` | **Start here for the code:** each idea in the diagrams, shown in the actual lines of all three versions |
| `engineering-notebook/howto-simulation-for-students.md` | Recording what the robot code does, without a robot (and driving the simulator with a controller) |

The first commit is FIRST's code exactly as downloaded; later commits show every
change we made, so the history is part of the explanation.

## Sources (not committed)

- KitBot Java code (zip): https://firstfrc.blob.core.windows.net/frc2026/KitBot/2026-kitbot-code.zip
- KitBot Java code guide (PDF): https://firstfrc.blob.core.windows.net/frc2026/KitBot/2026-kitbot-java-guide.pdf
- FIRST KitBot page: https://www.firstinspires.org/resources/library/frc/kitbot
- WPILib docs: https://docs.wpilib.org/en/stable/

Local copies live in `downloads/`, which is git-ignored.

## Toolchain

WPILib 2026.2.1 (JDK 17, GradleRIO 2026.2.1), REVLib 2026.0.5, NI FRC Game Tools 2026.
Open the robot projects with **2026 WPILib VS Code**, not a system-installed VS Code.
