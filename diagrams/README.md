# Diagrams

UML diagrams of the 2026 KitBot, written by hand in PlantUML (`.puml`), with
rendered `.png` next to each. Framework behavior shown in them was checked
against the WPILib 2026.2.1 source; times and voltages come from the
simulation tests (`kitbot/*/build/sim/`).

To get your own copy of plantuml in order to render your own copies of these diagrams, go to: https://plantuml.com/
It's open source and free. It's easy to use.

To see the **code** behind each diagram, read
`engineering-notebook/code-walkthrough.md`.

Edit with live preview: `plantuml diagrams/<name>.puml` (see
`engineering-notebook/howto-plantuml.md`).

## Suggested order for a student

1. **What are the pieces?** `timed-class-diagram`, then `classes-class-diagram`
2. **What has to be connected for a button to work?** `classes-objects-one-command`
3. **What happens when I press a button?** `timed-launch-sequence`, then `classes-launch-sequence-simple`
4. **What do the motors actually do?** `classes-launch-timing` (and `timed-launch-timing`)
5. **When does a command start and stop?** `command-lifecycle`
6. Pull out the full versions when someone asks "but what about the rest?"

## All diagrams

| Diagram | Type | Question it answers |
|---|---|---|
| `timed-class-diagram` | class | Timed version: what classes are there, and who owns what? |
| `classes-class-diagram` | class | Classes version: same, with subsystems and one class per command |
| `inline-class-diagram` | class | Inline version: same, with commands made by methods instead of classes |
| `timed-objects-after-boot` | object | Timed version: what exists once the robot starts? |
| `classes-objects-one-command` | object | What has to exist for **one** button to run **one** command? (start here) |
| `classes-objects-after-boot` | object | The same for the whole robot: every object and connection after `robotInit()` |
| `classes-startup-sequence` | sequence | How does `main()` build all of that, and where is each connection made? |
| `scheduler-tick-sequence` | sequence | What happens in one 20 ms loop of a command-based robot? |
| `timed-launch-sequence` | sequence | Timed version: holding launch for 2 s, call by call |
| `classes-launch-sequence-simple` | sequence | Classes version: holding launch for 2 s (simplified) |
| `classes-launch-sequence-full` | sequence | The same, with every framework step (bindings, race group, default command) |
| `timed-launch-timing` | timing | Timed version: button, branch taken, and motor volts over time |
| `classes-launch-timing` | timing | Classes version: button, running command, and motor volts over time |
| `command-lifecycle` | state | When does a command start, run, and stop, and why? |

## How to read the arrows (class diagrams)

| Arrow | Meaning | Example |
|---|---|---|
| hollow triangle ──▷ | *is a kind of* (`extends`) | Intake is a Command |
| filled diamond ◆── | *owns*: creates and keeps it | RobotContainer owns the subsystems |
| plain arrow ──> | *uses*: keeps a reference it was given | Intake uses CANFuelSubsystem |
| dashed arrow ┄┄> | creates, contains, or calls, but doesn't keep | RobotContainer creates Intake |
