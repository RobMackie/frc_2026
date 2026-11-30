# Engineering Journal: frc_2026

A running record of what we (a mentor and Claude, an LLM coding assistant) did,
decided, discarded, and plan to do next. Written so that someone else can follow
the same path, and so that either of us can pick the work back up after a gap.

Conventions:
- Newest entries go **at the bottom** of the Log. *Decisions*, *Discarded*, and
  *Next steps* are kept current (edited in place), not appended.
- People outside this collaboration are referred to by role (student, mentor),
  not by name.
- How-to details live in `howto-*.md` files next to this one; the journal links
  to them rather than repeating them.

---

## Where we left off (updated 2026-11-30)

*Read this first when resuming, whether you're the mentor or Claude.*

**State:** everything is committed and pushed to `RobMackie/frc_2026` (private).
The laptop has WPILib 2026.2.1 + FRC Game Tools 2026; all 2023 tools are
removed (NI shared software kept on purpose; Radio Config Utility 23 kept
for old radios, which needs a JDK via `JAVA_HOME`).

**What exists:**
- `kitbot/`: FIRST's Inline and Classes KitBots (unchanged apart from REVLib +
  GradleRIO 2026.2.1) and our `2026KitBotTimed`. All three build, and each has
  5 simulation scenarios in `src/test/` (`gradlew.bat test` writes
  `build/sim/*.txt` and `*.csv`).
- `diagrams/`: 14 PlantUML diagrams (+ PNGs), all **drafts awaiting mentor
  review**; index and student order in `diagrams/README.md`.
- `engineering-notebook/`: this journal; `code-walkthrough.md` (diagrams →
  code); `concepts-bindings-and-scheduling.md`; `howto-simulation-for-students.md`
  (student-friendly); `howto-sim-tests.md`, `howto-plantuml.md`,
  `howto-build-from-wsl.md`, `howto-git.md`, `howto-add-vendordep.md`,
  `howto-windows-from-wsl.md` (technical).

**Agreed next step:** compare **Mermaid vs PlantUML** on real diagrams (see Next
steps for a plan). The mentor is reviewing the work so far first.

**To resume as Claude:** start Claude Code from `~/pt_repo` (permissions and
memory are tied to it, D13); read this section, Next steps, and Decisions;
`git.exe -C /mnt/c/Users/rob.mackie/Documents/frc_2026 log --oneline | head` to
see the latest work. Ask the mentor for review feedback before starting
new diagrams.

**To resume as the mentor, without Claude:** everything Claude did has a howto.
Build/test: `howto-build-from-wsl.md`, `howto-sim-tests.md`. Diagrams:
`howto-plantuml.md` (`plantuml diagrams/<name>.puml`). Git and token:
`howto-git.md`. Pushing: `git.exe push` from the repo (the token helper is
configured in the repo's `.git/config`).

**Loose ends / things to know:**
- Scratch folder `C:\Users\rob.mackie\AppData\Local\Temp\frc_sim\` holds
  disposable copies (team `main`/`rat` branches, the Inline auto fix test).
  Safe to delete.
- The GitHub token expires about 90 days after 2026-11-29 (late Feb 2027).
  Replace it by overwriting `~/.secrets/frc_2026.token`.
- The interactive-simulator appendix in the student howto describes the Sim
  GUI from memory (panel names may differ); correct it after first use.
- After any Gradle build, run `gradlew.bat --stop`, or Windows may refuse to
  move or rename the project folder.

---

## Goals

1. **Get the mentor back up to speed** on current FRC code conventions (WPILib
   2026, command-based Java) well enough to help students untangle problems
   quickly without relearning the framework each time. Background: years of
   mentoring iterative/TimedRobot-style code; last close look at command-based
   was around 2019, before the current `wpilibj2` framework and command factories.
2. **Use diagrams as a communication tool**, first privately to frame
   explanations, later (if students and mentors see the value) as something the
   team keeps in its own repos.
3. **Be able to build and deploy** robot code from this laptop (Windows 11 +
   WSL2), and be ready to install the 2027 toolchain (Systemcore) in a few weeks.

## Decisions (current)

| # | Decision | Why |
|---|---|---|
| D1 | Study FIRST's 2026 KitBot, both versions (Inline and Classes) | Small, canonical, and the team's 2026FallKitBot repo is built from the Classes version |
| D2 | Write a third version, `2026KitBotTimed`, in TimedRobot "iterative" style | Iterative is easier for beginners; three versions of one behavior make the comparison concrete |
| D3 | Diagrams are hand-authored (by Claude, reviewed by the mentor), not mechanically generated | The value is in choosing the abstraction; generated diagrams carry every base class and import |
| D4 | Diagram set: class (simple), **object** (what exists after boot and how it's wired), **sequence with explicit scheduler ticks** (button press to motor), **timing** (motor voltages over time), **command lifecycle state** diagram | Each one answers a different question; see "Diagram plan" below |
| D5 | Author in PlantUML first (the mentor's `~/bin/plantuml` live-preview script); compare with Mermaid on real diagrams later | PlantUML supports timing diagrams (Mermaid doesn't); Mermaid renders natively on GitHub. Decide on evidence, not feature lists |
| D6 | Private GitHub repo `frc_2026`, rooted at `C:\Users\rob.mackie\Documents\frc_2026` | No buy-in yet from team; keeps journal + diagrams + code together |
| D7 | Use **Windows Git (`git.exe`)** for this repo, also when called from WSL | One config, one line-ending behavior, shared with VS Code. See [howto-git.md](howto-git.md) |
| D8 | Auth with a **fine-grained personal access token**, scoped to only this repo, Contents read/write, ~90-day expiry, stored in WSL `~/.secrets/`, never pasted into chat | Mentor avoids Git Credential Manager on a shared laptop; a single-repo token limits damage if found |
| D9 | FIRST's zip and PDF guide are **not** committed (`downloads/` is git-ignored) | The PDF is FIRST's copyrighted document; README links to the source instead |
| D10 | First commit = FIRST's code byte-for-byte as downloaded; our changes come in later commits | The history itself documents what we changed and why |
| D11 | `2026KitBotTimed` design: `TimedRobot`; plain classes `Drivetrain` and `FuelMechanism` (no SubsystemBase); one flat package; no WPILibNewCommands vendordep; teleop is an if/else chain checked every 20 ms; launch spin-up uses a `Timer` started on the button-press edge; autonomous is a timeline on a `Timer` | Every part of the robot's behavior can be read top to bottom in `teleopPeriodic()` and `autonomousPeriodic()` |
| D12 | The Timed version does what FIRST's code is **meant** to do, not what its bugs do. Autonomous = drive, spin up, launch (Inline's intent). Dashboard names are defined once as constants, so the key typos (Finding 3) can't happen | It's a reference for "what correct looks like"; each difference is commented in the code |
| D14 | Diagrams come in pairs: a **simple** one (one command, one subsystem) to walk through with a student, and a **full** one to answer "what about the rest of the robot?" | Mentor feedback: the full object diagram nearly read as "too complicated" at first sight, even to an experienced engineer, though its detail turned out to be valuable |
| D15 | Line style per diagram: straight (`skinparam linetype ortho`) where it stays clean (small diagrams), curved where straight lines cross and collide (large ones). Each file has a comment showing how to switch | Preferences vary by audience; it's a one-line change |
| D13 | Claude Code permissions for this repo live in `~/pt_repo/.claude/settings.local.json`; sessions start from `~/pt_repo` | Claude is (rightly) blocked from editing its own permission settings, so the mentor applied the change. Saved memory is tied to the `~/pt_repo` project |

## Discarded alternatives

- **Keeping the 2023 toolchain around.** Removed (see Log 2026-11-27). Separate
  per-year WPILib folders mean nothing needed it.
- **Auto-generating class diagrams from source.** Too noisy for ~15 classes; we
  hand-author instead (D3).
- **Diagramming only the command-based code.** The mentor first assumed this, but
  after reading the code, comparing command-based with iterative turned out to
  be the most useful view (D2).
- **Looking at the team's 2018 code for the comparison.** Dropped by the mentor's
  choice; the new TimedRobot KitBot is a cleaner comparison point.
- **A plain call-chain diagram for "button to motor."** It can't show what
  really happens. Nothing calls from the button to the motor: the binding is
  *registered* at boot, the button is *polled* each 20 ms tick, and the motor
  controller holds its last command between ticks. Replaced by a sequence
  diagram with ticks plus a timing diagram (D4).
- **Git Credential Manager.** Declined by the mentor (shared-keyboard concern); token instead (D8).
- **An autonomous chooser (`SendableChooser`) in the Timed version.** FIRST's
  chooser offers only one option; leaving it out keeps the code focused. Easy
  to add back once there's a second auto.
- **Making the Timed version match command-based "last button pressed wins".**
  That needs an extra state variable that beginners would have to understand.
  We used a fixed priority (launch > intake > eject) instead, and say so in a
  comment. It's a real behavior difference worth showing students.

## Diagram plan

| Diagram | Question it answers | Status |
|---|---|---|
| Class diagrams (Inline vs Classes vs Timed) | What are the pieces and how do the types relate? | **drafts for review**: `timed-`, `classes-`, `inline-class-diagram.puml` |
| Object diagram after `robotInit` | What has to be set up so a command and subsystem are connected and active? | **drafts for review** (Classes): simple `diagrams/classes-objects-one-command.puml` (one button, one command, one subsystem: start here) and full `diagrams/classes-objects-after-boot.puml` (whole robot) |
| Sequence: operator holds right bumper (LaunchSequence), then releases | What happens from button press to motor, tick by tick? | **drafts for review** (Classes): `diagrams/classes-launch-sequence-simple.puml` and `-full.puml` |
| Sequence: one scheduler tick | What does `CommandScheduler.run()` do every 20 ms? | **draft for review**: `scheduler-tick-sequence.puml` |
| Sequence: startup / bindings | How does `Main` → `Robot` → `RobotContainer` build everything? | **draft for review**: `classes-startup-sequence.puml` |
| Timing: LaunchSequence voltages | What do the motors actually do, and when? | **draft for review** (Classes): `diagrams/classes-launch-timing.puml` |
| State: command lifecycle | scheduled → initialize → execute/isFinished → end(interrupted); requirements; default commands | **draft for review**: `diagrams/command-lifecycle.puml` |
| Same views for the Timed version | Why iterative is easier to read, and what command-based buys | **drafts for review**: `timed-objects-after-boot`, `timed-launch-sequence`, `timed-launch-timing` (+ `timed-class-diagram`) |

## Findings in FIRST's KitBot code

Findings 1–5 were found by reading the code; 6–7 came from the simulation
tests (2026-11-29, see [howto-sim-tests.md](howto-sim-tests.md)). None are
confirmed on a real robot yet.

1. **Inline autonomous never launches.** *Confirmed in simulation.* `Autos.java:22`
   uses `driveArcade(() -> 0, () -> 0)` as a "stop" step. The comment says it
   ends immediately, but `driveArcade` is built with `this.run(...)`, which
   never finishes. The robot drives about 0.28 s, then does nothing for the
   rest of autonomous.
   *Fix tested in simulation (2026-11-30):* `.withTimeout(0.02)` on that step
   makes the auto drive, spin up at 0.30 s, launch at 1.30 s, stop at ~10.3 s.
2. **The two autos differ.** *Confirmed in simulation.* Inline is meant to
   drive, stop, spin up 1 s, launch 9 s, stop (but see 1). Classes drives
   0.25 s, then launches for 10 s **without spinning up**: fuel is pushed into a
   launcher that isn't up to speed.
3. **Dashboard key typos.** Each subsystem posts tuning values to the dashboard
   by name, and the commands read them back by name. Two reads use a name that
   was never posted, so they silently fall back to the constant:
   - Inline `CANFuelSubsystem.eject()` reads `"Intaking launcher roller value"`;
     the posted name is `"Intaking intake roller value"`.
   - Classes `SpinUp` reads `"Launching spin-up feeder value"`; the posted name is
     `"Spin-up feeder roller value"`.

   The simulation can't show this one: the fallback equals the posted value
   until someone changes the number on the dashboard. That's what makes it
   nasty: it only shows up *while someone is tuning*.
4. **REVLib deprecation.** `SparkMax.configure(config, ResetMode, PersistMode)` is
   marked for removal in REVLib 2026.0.5 (18 warnings per project).
5. **Classes `Launch` and `SpinUp` don't stop motors in `end()`.** They rely on
   the fuel subsystem's default command (`run(stop)`) to take over. This works,
   but it's easy to miss when debugging. *Simulation shows the cost:* after the
   launch button is released, the motors keep running for one more 20 ms loop,
   until the default command is scheduled.
6. **In command-based code, an interrupted command doesn't come back.**
   *(Simulation.)* Hold intake, then press launch: launch takes the fuel
   subsystem and the intake command is **cancelled**. Release launch while
   still holding intake, and **everything stops**. `whileTrue` only starts a
   command when the button *goes down*, so the held intake button does nothing
   until it's pressed again. This happens in both Inline and Classes. The
   Timed version resumes intake. Students will ask "I'm holding intake, why did
   it stop?" This is a good first example for the sequence diagrams.
7. **"Half speed" isn't half output.** *(Simulation.)* `arcadeDrive(0.5, 0)` gives
   about 0.24 motor output: `DifferentialDrive` applies a 0.02 deadband, then
   squares the input: ((0.5 − 0.02) / 0.98)² ≈ 0.24. This is the same in all
   three versions.
8. **The autonomous chooser is never published.** *(Code reading, 2026-11-29.)*
   Both RobotContainers create a `SendableChooser` and set a default, but never
   call `SmartDashboard.putData(...)`, so it never appears on the dashboard,
   despite the comment saying the options "show up in the Dashboard". Harmless
   with one auto; if students add options, they won't be able to pick them.

### Related: the team's `2026FallKitBot` repo, `rat` branch (as of 2026-11-29)

`main` is FIRST's Classes version unchanged. A student-team branch had an open
question: *which fuel constant has the wrong sign, or which call site uses the
wrong constant? The intake roller spins up correctly, then reverses.* Notes:
- In `LaunchSequence` the **feeder** reverses by design (−6 V spin-up, then +9 V
  launch); the intake/launcher roller stays at +10.6 V. If the roller seen
  reversing is the physical intake/launcher roller, the code is driving it as
  the feeder.
- The branch **swapped the fuel CAN IDs (5↔6)**. `inverted(true)` and the current
  limits are attached to the Java object, so they follow the ID to the other
  physical motor. *(Correction: an earlier version of this note said the
  11-11 commit did this. That commit only swapped the right drive IDs 3↔4;
  the fuel swap is in the 11-27 commit.)*
- A change to `Launch.java` (fallback `12`) has **no effect**: the subsystem
  already posts that dashboard name with 9, so the fallback is never used.
- Students reportedly got two KitBots collecting and shooting on 2026-11-28; how
  they fixed it is unknown, and it may not be pushed. → Ask, then diagram the
  LaunchSequence anyway (it's the first planned sequence + timing diagram).

**Simulation of the `rat` branch (2026-11-29).** Exported the team's `main`
and `rat` branches into a scratch folder outside this repo, added our Classes
sim tests plus a hardware report (each motor object's CAN ID, `inverted`, and
follower setting as REVLib holds them), and ran both.

| Commit | Change |
|---|---|
| 11-11 | Right drive IDs 3↔4 (leader/follower swapped) |
| 11-25 | `LAUNCHING_LAUNCHER_VOLTAGE` 10.6 → −10.6; Launch feeder fallback → −12 |
| 11-27 | Launcher voltage back to 10.6; **fuel IDs swapped** (feeder 6→5, intake/launcher 5→6); fallback → 12 |

- **Per code role, `rat` behaves exactly like FIRST's code.** All timelines
  match `main` (within the usual one-loop jitter). The only changes still in
  effect are which CAN ID plays which role.
- **The ID swap fits the 11-25 symptom.** Before it, the only roller the code
  reverses during the launch sequence is the *feeder* (−6 V → +9 V). So the
  roller seen "spinning up, then reversing" was being driven as the feeder.
  The likely explanation is that on their robot the intake/launcher motor is on
  CAN 6 and the feeder on CAN 5, opposite to FIRST's numbering. This is
  **inferred**, since simulation can't see wiring. Confirm with REV Hardware
  Client: spin each CAN ID and see which roller moves.
- The 11-25 sign flip couldn't fix it: it changes the launcher's direction in
  both spin-up and launch, not the reversal between them. Reverting it on 11-27
  was right.
- The right drive leader/follower swap is harmless: both motors drive the same
  gearbox, and the follower copies the leader.
- `rat` still has the Classes-version bugs: autonomous without spin-up
  (finding 2), interrupted intake not resuming (finding 6), and the `SpinUp`
  dashboard name typo (finding 3).
- Two ways forward for the students: keep their fix (correct for their
  robot), or renumber the controllers to FIRST's IDs in REV Hardware Client so
  their code stays identical to FIRST's.

---

## Next steps

**Open, in rough order:**

- [ ] **Mentor:** review the diagrams (`diagrams/README.md` order), the code
      walkthrough, and the student simulation howto; note anything confusing
      or wrong.
- [ ] **Claude: Mermaid vs PlantUML comparison (agreed next step, D5).** Plan:
      1. Redraw 2–3 of our diagrams in Mermaid: `classes-objects-one-command`
         (as a class/flowchart, since Mermaid has no object diagram),
         `classes-launch-sequence-simple` (sequence), `command-lifecycle` (state).
      2. Check how each renders on GitHub (Mermaid in Markdown renders
         natively; PlantUML needs the PNG committed).
      3. Write up: syntax side by side; what Mermaid can't do (timing diagrams,
         object diagrams, some layout control); student workflow for each
         (edit in the GitHub web editor / VS Code preview vs. a jar + Java);
         a recommendation for the team's competition repo.
- [ ] **Mentor:** try the interactive simulator with an Xbox controller
      (appendix of `howto-simulation-for-students.md`); report mismatches.
- [ ] **Mentor:** find out how students fixed the `rat` fuel-direction problem
      and whether it was pushed; confirm with them which roller is on CAN 5 vs
      6 (REV Hardware Client); tell them about findings 2, 3, 6 and 8 (and the
      tested fix for finding 1).
- [ ] **Mentor:** read `2026KitBotTimed/Robot.java` and say whether it reads the
      way you'd want a beginner to see it.
- [ ] **Path planning for 2027 (mentor request, 2026-11-29):** learn the
      2027 replacements for **PathWeaver** well enough to help students use them.
      The two alternatives are most likely **PathPlanner** and **Choreo**. To
      verify against WPILib's 2027 docs and release notes.
      - The team's `2026Robot` already has both vendordeps
        (`PathplannerLib-2026.1.2.json`, `ChoreoLib2026.json`), so start by
        finding how the students used them in 2026.
      - Questions: what each tool is for, how its autos plug into command-based
        code (`AutoBuilder` / `NamedCommands` vs Choreo's trajectory API), what
        changes for 2027/Systemcore, and which fits the team.
      - Possible deliverables: a howto, and a sequence diagram of "auto selected
        → path followed → mechanism command triggered at an event marker".
- [ ] **In a few weeks:** install WPILib 2027 (Systemcore; new Driver Station;
      2026 projects need importing, vendordeps replaced) and see how much of
      this carries over. Possibly re-run the KitBot simulation tests on 2027.
- [ ] Optional: the team's 2026Robot uses AdvantageKit IO layers (`ElevatorIO`,
      `ElevatorIOReal`, `ElevatorIOSim`, ...). Worth one diagram + walkthrough
      section before students bring problems from that code.

**Done:**

- [x] Environment: 2023 tools removed; WPILib 2026.2.1 + Game Tools 2026 installed. *(11-27 – 11-29)*
- [x] Repo `frc_2026` created and pushed; fine-grained token + credential helper; Claude permissions (D13). *(11-29)*
- [x] `2026KitBotTimed` written and builds. *(11-29)*
- [x] Simulation tests in all three projects (5 scenarios, `.txt` + `.csv`); `rat` branch simulated. *(11-29 – 11-30)*
- [x] All 14 diagrams in the diagram plan (drafts for review). *(11-29)*
- [x] `concepts-bindings-and-scheduling.md`, `howto-simulation-for-students.md`, `code-walkthrough.md`. *(11-29 – 11-30)*
- [x] Fix for finding 1 tested in simulation (not applied to FIRST's code). *(11-30)*

---

## Log

### 2026-11-27: Environment audit, 2023 removal, KitBot download
- Audited the Windows side from WSL: only **2023** FRC tools were installed
  (WPILib 2023, NI Game Tools 2023 / Driver Station 23.1, Radio Config 23.0.2).
- Found 2026 links: WPILib 2026.2.1 ISO, NI FRC Game Tools 2026, FIRST KitBot
  page. Noted 2027 status: WPILib `2027.0.0-alpha-8` (2026-10-30); 2027 brings
  Systemcore, a new Driver Station, and no in-place upgrade from 2026 projects.
- Downloaded FIRST's 2026 KitBot zip and Java guide PDF.
- Removed WPILib 2023 (3.5 GB) and the 2023-only Gradle cache (422 MB).
  The shortcuts in the all-users Desktop and Start Menu needed admin rights;
  the mentor deleted those by hand.
- *LLM-collaboration notes:*
  - The assistant's permission system blocked its own bulk-delete command. The
    mentor ran it instead with `! <command>`.
  - The first version of that command failed because **bash expanded PowerShell's
    `$_`** inside double quotes. Fix: escape it as `\$_`. See
    [howto-windows-from-wsl.md](howto-windows-from-wsl.md).

### 2026-11-29: Post-reboot audit, 2026 install verified, first build
- After the NI uninstall and reboot, audited again. The FRC-specific parts were
  gone, but NI's shared layer (54 entries, 7 services) remained. Decision: leave
  it, since Game Tools 2026 upgrades it in place (and it did).
- Kept the **FRC Radio Configuration Utility 23.0.2** for old OM5P radios on test
  robots this spring. Discovered it finds Java via
  `%PUBLIC%\wpilib\{2020,2022,2023}\jdk`, then `JAVA_HOME`, then `PATH`, so
  deleting WPILib 2023 left it without Java. Mentor will point `JAVA_HOME` at a
  suitable JDK when needed.
- Verified the 2026 toolchain: WPILib 2026.2.1 (Temurin 17.0.16, VS Code
  extension, roboRIO toolchain, AdvantageScope, Elastic), FRC Driver Station
  26.0.0, roboRIO Imaging Tool with 2026 v1.2 images, NI Package Manager 26.8.1.
- Summarized `~/bin/plantuml`: renders a `.puml` file, watches it for changes,
  shows the PNG in `feh` with auto-reload, and edits in `gvim`; closing gvim
  stops the rest. See [howto-plantuml.md](howto-plantuml.md).
- Added REVLib 2026.0.5 to both KitBot projects and bumped GradleRIO to 2026.2.1;
  **both build**. See [howto-build-from-wsl.md](howto-build-from-wsl.md) and
  [howto-add-vendordep.md](howto-add-vendordep.md).
- Read all KitBot source plus the team's 2025Robot, 2026Robot (command-based with
  AdvantageKit IO layers, about 9k lines), and 2026FallKitBot repos. Findings above.
- Clarified a point of confusion: **both KitBot projects are command-based.**
  "Inline" vs "Classes" is about *how commands are written*. The iterative
  layer still exists underneath: `Main` → `RobotBase.startRobot(Robot::new)` →
  `Robot extends TimedRobot` (successor of `IterativeRobot`), and
  `robotPeriodic()` calls `CommandScheduler.getInstance().run()` every 20 ms.
- Created this repo: renamed `Documents\FRC` → `Documents\frc_2026`, set up the
  layout, commit 1 = FIRST's code (verified identical to the zip), commit 2 =
  REVLib + GradleRIO.
  - The rename first failed: a Gradle daemon left over from the build, and a
    VS Code window, held files open.
  - Also noticed the mentor had opened the code in the **system** VS Code rather
    than **2026 WPILib VS Code**, which lacks WPILib's build/deploy commands.
- Pushed to GitHub (`RobMackie/frc_2026`, private) with a fine-grained token
  scoped to this repo.
  - The mentor first ticked **Actions** while creating the token; the push
    permission is **Contents**. The "2" that appeared was a count of permissions
    (Actions plus the automatic Metadata), not of repositories.
  - Windows Git calls a WSL helper script for the token. The first attempt
    failed because Git for Windows' shell rewrote the `/home/...` path; fixed
    with `MSYS_NO_PATHCONV=1`. See [howto-git.md](howto-git.md).
- Permissions: Claude tried to add allow rules for this repo to its own
  settings and was blocked ("undermining oversight"), which is the right
  behavior. The mentor applied the rules by hand (D13).
- Wrote **`kitbot/2026KitBotTimed`** (D11, D12): `Robot.java` (all behavior),
  `Drivetrain.java`, `FuelMechanism.java`, `Constants.java` (FIRST's plus
  `AutoConstants`), and `Main.java` (unchanged). Builds, with only the same 18
  REVLib deprecation warnings as FIRST's projects.
- Mentor request: learn the 2027 replacements for PathWeaver (added to Next steps).
- **Simulation tests** (`src/test/java/frc/robot/` in all three projects):
  a harness drives each project's real `Robot` methods with a simulated Driver
  Station, Xbox buttons and clock, and records the four motors through REV's
  `SparkMaxSim`. Four scenarios per project write timelines to `build/sim/`.
  The Timed tests check intended behavior; the FIRST-project tests only record.
  All 12 pass. Results: findings 1 and 2 confirmed, new findings 6 and 7.
  - *First attempt hung for 10 minutes.* `SimHooks.stepTiming()` waits for every
    Notifier, and TimedRobot's own Notifier never answers when a test calls the
    robot's methods directly. Fixed with `stepTimingAsync()`, plus a 60 s
    `@Timeout` so a hang fails fast. Found with a thread dump (`jstack`).
  - *A correction:* switch times can vary by one 20 ms loop between runs. An
    explanation Claude gave for a 1.52 s (vs 1.50 s) launch start was wrong;
    one-loop differences shouldn't be read as meaningful.
- **First diagram: object diagram, Classes version, after `robotInit()`**
  (`diagrams/classes-objects-after-boot.puml` + `.png`). Shows every instance
  and who references whom, plus the four connections a button press needs to
  reach a motor: ① subsystem registered (automatic, in SubsystemBase's
  constructor), ② command requires its subsystem, ③ command bound to a button
  or set as a default, ④ `robotPeriodic()` calls `CommandScheduler.run()`.
  - Before drawing, verified each framework detail in the WPILib 2026.2.1
    **source** (the `-sources.jar` under `C:\Users\Public\wpilib\2026\maven`),
    rather than from memory: self-registration, the default button loop,
    `whileTrue` = schedule on press / cancel on release, `withTimeout` =
    ParallelRaceGroup + WaitCommand, `run()` = RunCommand, groups require the
    union of their children's requirements, and the order of steps inside
    `CommandScheduler.run()` (subsystem periodic → poll buttons → execute /
    isFinished / end → queued schedules → default commands).
  - Point the diagram makes visible: RobotContainer *creates* the commands but
    keeps no reference to them; only the scheduler's bindings do.
- **Mentor feedback on the full object diagram:** a lot of good information, but
  it nearly read as "too complicated" at first sight. Response:
  - Added a **simple** version (`classes-objects-one-command.puml`): one
    button, one command (Intake), one subsystem, the same four numbered
    connections, straight lines. To walk through with a student first (D14).
  - Tried straight lines on the full diagram: worse at that size (crossings,
    colliding labels), so it stays curved (D15).
- **Mentor question: how are bindings expressed, and does the scheduler start a
  command when its input becomes true, or is the command already scheduled and
  watching the input?** Answer: the scheduler watches. A binding is a small
  edge-detecting object in the scheduler's button loop; on a change it calls
  `schedule()` or `cancel()`. Commands are passive until started. Written up,
  with WPILib source excerpts, in
  [concepts-bindings-and-scheduling.md](concepts-bindings-and-scheduling.md).
- **LaunchSequence sequence diagrams** (Classes), simple and full, using the
  simulator's times (press 0.50 s, launch 1.50 s, release 2.50 s, motors stop
  2.52 s).
  - Simple: operator, scheduler, LaunchSequence / SpinUp / Launch / fuel default
    command, fuelSubsystem, the two SPARK MAXes.
  - Full: adds the robot loop, the binding object with its previous/current
    edge check, the ParallelRaceGroup + WaitCommand hidden inside
    `withTimeout(1)`, the default command being interrupted at the press, and
    the scheduler's step numbers.
  - Checked against WPILib source first: when the wait ends, the race ends
    SpinUp with `interrupted = true`, and `Launch.initialize()` runs in the same
    tick. On release, `Launch.end()` is empty, so the motors keep running until
    the default command's first `execute()` on the next tick.
- **LaunchSequence timing diagram** (`diagrams/classes-launch-timing.puml`): the
  right bumper, the command using the fuel subsystem, and both roller voltages
  over 3 s, from the simulator's numbers. The feeder's −6 V → +9 V reversal is
  drawn to scale. The legend notes how Inline and Timed differ (they stop at
  release, not one tick later).
  - PlantUML took a few tries. `robust` rows can't take quoted multi-word state
    names in a `has` list, and otherwise stack levels in order of first
    appearance (−6 V drawn above 0 V). Switched to `analog` rows: true voltage
    scale, a helper point 20 ms before each change to keep steps vertical, the
    time axis hidden, and highlight bands for times. Analog rows can't carry
    notes, so the explanations went into the legend. Recorded in
    [howto-plantuml.md](howto-plantuml.md).
- **Command lifecycle state diagram** (`diagrams/command-lifecycle.puml`): Not
  running → schedule() (the scheduler decides: ignored, or starts after
  interrupting whatever holds the needed subsystems) → Running (initialize
  once, then execute / isFinished? each tick) → back to Not running by
  `end(false)` (finished) or `end(true)` (cancelled, interrupted, or robot
  disabled). Notes cover commands inside groups and the "already composed"
  exception; the legend gives KitBot examples (Intake, WaitCommand, Drive,
  the auto).
  - Checked first in WPILib source: `runsWhenDisabled()` defaults to false
    (commands are cancelled on disable); the default interruption behavior is
    kCancelSelf (a new command wins); scheduling a command that's already in a
    group throws `IllegalArgumentException` ("Commands that have been composed
    may not be added to another composition or scheduled individually!"). That
    last one is a likely student error.
- **Remaining diagrams, all drafts for review** (mentor asked for all of them at
  once; index and suggested student order in `diagrams/README.md`):
  - Class diagrams for Timed, Classes and Inline, each with a "how to read the
    arrows" key. The Classes one was redrawn once: 8 identical "extends Command"
    arrows made it tangled, so it shows one representative arrow plus a note,
    and its rows follow the arrows (WPILib on top, SPARK MAX at the bottom).
  - `classes-startup-sequence`: main() → robotInit() → RobotContainer fields
    (subsystems register themselves) → configureBindings() → the loop, with
    each of the four connections marked where it's made. Checked in source:
    `startCompetition()` calls `robotInit()` once, then `loopFunc()` every
    20 ms; `setDefaultCommand` throws "Default commands must require their
    subsystem!" (another likely student error).
  - `scheduler-tick-sequence`: one loop in full, with driving plus an intake
    press, so every step has something to show.
  - Timed counterparts: objects after startup, launch sequence, launch timing.
  - New **finding 8**: the auto chooser is never published to the dashboard.
- Mentor: next, read the code itself to see "the shape of the text" that
  produces these relationships and call chains.
- **Student-friendly simulation howto**
  ([howto-simulation-for-students.md](howto-simulation-for-students.md)),
  written for a 15-year-old and a mentor. Covers running the scripted
  scenarios (WPILib: Test Robot Code), reading a timeline, charting the CSV in
  Excel or Sheets, writing a scenario, turning it into a check, and reusing it
  on another project. Appendix: the interactive simulator with an Xbox
  controller (Sim GUI, dragging into Joystick slots 0/1, Robot State, live
  dashboard edits, AdvantageScope).
  - To support it, the harness now also writes **`build/sim/<scenario>.csv`**,
    one row per 20 ms loop, for spreadsheets.
  - The howto's example scenario (`eject-during-spinup`) is now a real fifth
    scenario in all three projects, so the example is known to work. The
    result is a good teaching point: in Timed, eject is ignored (fixed
    priority); in Classes and Inline, eject interrupts the launch (the newest
    command wins).
  - Checked against the installed extension: the VS Code commands are
    "WPILib: Test Robot Code" and "WPILib: Simulate Robot Code", and **Deploy
    runs the tests too** (a failing test blocks deploy; "Change Skip Tests On
    Deploy Setting" turns that off).
  - The appendix's simulator-window details (panel names, keyboard joysticks)
    come from memory of the Sim GUI, not checked against 2026; the text says
    names may shift a little.
- Noted the next big task: **code walkthrough** (see Next steps).

### 2026-11-30: Code walkthrough
- **[code-walkthrough.md](code-walkthrough.md):** each diagram idea shown in the
  actual lines of Timed, Classes and Inline side by side, with GitHub line
  links. Sections: where things live; startup; the 20 ms heartbeat (④);
  ownership; ① `extends SubsystemBase`; ② `addRequirements` vs `this.run(...)`;
  ③ `whileTrue` vs if/else; default commands vs the final `else`; launch three
  ways; the lifecycle methods in text, with a factory table; autonomous three
  ways; Java shapes (lambdas run *later*, suppliers, chaining); and a "button
  does nothing" search checklist.
  - Checked in WPILib source what each factory builds: `run` → RunCommand,
    `runOnce` → InstantCommand, `runEnd` → FunctionalCommand (execute + end,
    never finishes), `startEnd` → StartEndCommand, `andThen` →
    SequentialCommandGroup, `finallyDo` → wrapper adding to `end()`.
  - A shape difference this exposed: Classes `Intake` sets the rollers once
    (initialize); Inline's `runEnd(() -> intake(), ...)` sets them every tick
    (execute), so Inline picks up live dashboard tuning while the button is
    held.
  - **Tested the fix for finding 1** in a scratch copy of Inline: adding
    `.withTimeout(0.02)` to the stuck "stop" step makes the auto work as FIRST
    intended. (Not applied to the repo's copy of FIRST's code.)
- Links to the walkthrough and the student simulation howto added to `README.md`
  and `diagrams/README.md`.
