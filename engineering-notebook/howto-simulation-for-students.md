# Recording what your robot code does, without a robot

*A how-to for students and mentors. You need: a laptop with WPILib 2026
installed, and a robot project. You do **not** need a robot, a controller,
or a battery.*

---

## The idea in one paragraph

Your robot code doesn't really know whether it's on a robot. It reads buttons
and sticks, and it tells motor controllers what to do. In a **simulation**,
WPILib pretends to be the robot: it gives your code fake buttons, a fake
clock, and fake motor controllers that remember what they were told. So we
can write a short **script** that says "start teleop, wait half a second, press
the right bumper, hold it for 2 seconds, let go", run the *real* robot code
against it, and **record what every motor was told to do, every 20 ms**. That
recording is the data behind our timing diagrams. It's like a flight recorder
for your code.

Why bother?

- **Answer questions without a robot.** "What does the feeder do when I press
  launch?" Run it and look.
- **Catch bugs before the robot does.** The KitBot simulation found that
  FIRST's Inline autonomous never launches, and that releasing launch while
  holding intake stops everything.
- **Make it stay fixed.** Once you know what *should* happen, the script can
  check it every time you build, and complain if someone breaks it.

---

## Part 1: Run the scenarios we already have

Each KitBot project in this repo (`kitbot/2026KitBotTimed`, `...Inline`,
`...Classes`) already has four scenarios:

| Scenario | What the script does |
|---|---|
| `autonomous` | Runs 15 s of autonomous |
| `teleop-launch` | Holds the right bumper (launch) for 2 s, then lets go |
| `teleop-intake-eject` | Holds the left bumper (intake) 0.5 s, then A (eject) 0.5 s |
| `teleop-two-buttons` | Holds intake, adds launch, lets go of launch, lets go of intake |
| `eject-during-spinup` | Presses launch, then eject during spin-up (the example in Part 4) |

**To run them:**

1. Open the project folder in **2026 WPILib VS Code** (the one with the WPILib
   icon, not a regular VS Code).
2. Press **Ctrl+Shift+P**, type **Test Robot Code**, and pick
   **WPILib: Test Robot Code**.
3. Wait for `BUILD SUCCESSFUL` in the terminal (a few seconds).

*(Or, from a terminal in the project folder: `.\gradlew.bat test` on Windows,
`./gradlew test` on Mac/Linux.)*

**Where the results go:** `build/sim/` inside the project. For each scenario
there are two files:

- `teleop-launch.txt`: easy to **read**. One line each time something changes.
- `teleop-launch.csv`: easy to **chart**. One row for every 20 ms loop.

Note: **Deploy runs these tests too.** If a test fails, the deploy stops.
That's on purpose (don't send broken code to the robot), but if you ever
need to deploy anyway, there's a VS Code command **WPILib: Change Skip Tests
On Deploy Setting**.

---

## Part 2: Read a timeline

Here's `build/sim/teleop-launch.txt` from the Timed version:

```
   t (s)     feeder   launcher     driveL     driveR   note
    0.00       0.00       0.00       0.00       0.00
    0.50      -6.00      10.60       0.00       0.00   right bumper DOWN
    1.50       9.00      10.60       0.00       0.00
    2.50       0.00       0.00       0.00       0.00   right bumper UP
```

Read it like this:

- **t (s)** is seconds since the scenario started.
- Each motor column is **what the code told that motor controller to do**.
  - The fuel rollers use `setVoltage`, so their numbers are **volts** (−12 to +12).
  - The drive motors use `set`, so their numbers are a **fraction of full
    power** (−1 to +1).
- **note** is what the script did at that moment.

So: at 0.50 s the operator pressed launch, and the feeder went to −6 V
(backwards) while the launcher spun up at +10.6 V. One second later the feeder
flipped to +9 V to push fuel into the launcher. At 2.50 s the button was
released and everything stopped.

Compare the Classes version of the same file and you'll see one extra line at
**2.52 s**: its motors stop one loop *later*. (Why? See
`diagrams/classes-launch-sequence-simple.png`.) Comparing timelines like this
is how we find differences between versions of the code.

---

## Part 3: Make a chart

1. Open `build/sim/teleop-launch.csv` in **Excel** or **Google Sheets**
   (Sheets: File → Import → Upload).
2. Select the `t_s` column and the `feeder` and `launcher` columns.
3. Insert → Chart → **Line chart**, with `t_s` as the X axis.

You'll see the feeder line drop to −6, jump to +9, then fall to 0. That's the
same picture as `diagrams/timed-launch-timing.png`, made from your own run.

*(Tip: a "stepped line" chart, if your spreadsheet has one, looks most like
what the motor really does, because the value only changes once per loop.)*

---

## Part 4: Write your own scenario

Scenarios live in `src/test/java/frc/robot/KitBotSimTest.java`. Each one is a
method with `@Test` above it. Here's a new one you could add. It asks: *what
happens if you press eject while the launcher is still spinning up?*

```java
@Test
@Order(5)
void ejectDuringSpinUp() throws Exception {
  sim.reset();                              // start a fresh recording, clock at 0
  sim.enter(SimHarness.Mode.TELEOP);        // switch the fake robot to teleop

  sim.run(0.5);                             // let 0.5 s pass (25 loops of 20 ms)
  sim.operator.setRightBumperButton(true);  // press launch
  sim.run(0.5);                             // 0.5 s: still spinning up
  sim.operator.setAButton(true);            // also press eject
  sim.run(0.5);
  sim.operator.setAButton(false);           // let go of eject
  sim.operator.setRightBumperButton(false); // let go of launch
  sim.run(0.5);

  sim.writeTimeline("eject-during-spinup",  // file name in build/sim/
      VERSION + ": press eject during spin-up",   // title at the top
      Map.of(0.5, "launch DOWN", 1.0, "eject DOWN", 1.5, "both UP"));  // notes
}
```

Then run **WPILib: Test Robot Code** again and open
`build/sim/eject-during-spinup.txt`. (This scenario is already in all three
KitBot projects, so you can just run it.) Try it on both Timed and Classes.
Do they agree? Can you explain why or why not?

<details>
<summary><b>Answer</b> (try it first!)</summary>

They **don't** agree:

```
Timed:    1.00  eject DOWN   feeder -6.00  launcher 10.60   (eject ignored, still spinning up)
Classes:  1.00  eject DOWN   feeder 12.00  launcher -10.00  (eject wins)
```

- **Timed:** `teleopPeriodic()` checks the buttons in a fixed order:
  launch first, then intake, then eject. While launch is held, the `if` for
  launch is true, so eject's `else if` is never reached.
- **Classes / Inline:** pressing A schedules the Eject command. It needs the
  same subsystem as LaunchSequence, so the scheduler **interrupts**
  LaunchSequence and runs Eject. In command-based code, by default, **the
  newest command wins**.

Neither is "wrong". They're different rules, and the simulation shows
exactly which rule your code follows.
</details>

**The building blocks:**

| You want to... | Write |
|---|---|
| Start a new recording | `sim.reset();` |
| Put the robot in a mode | `sim.enter(SimHarness.Mode.TELEOP);` (or `AUTONOMOUS`, `DISABLED`) |
| Let time pass | `sim.run(seconds);` (always in steps of 0.02 s) |
| Press / release an operator button | `sim.operator.setAButton(true);` / `false` |
| Other buttons | `setBButton`, `setXButton`, `setYButton`, `setLeftBumperButton`, `setRightBumperButton`, ... |
| Move a stick (driver) | `sim.driver.setLeftY(-0.5);` (forward is **negative** Y on an Xbox stick) |
| Save the results | `sim.writeTimeline("file-name", "title", notes);` |

**Watching a different motor:** near the top of `KitBotSimTest.java`, the
`setUp()` method has lines like:

```java
.watch("feeder", FEEDER)
```

`FEEDER` is the "path" from the `Robot` object to that motor's variable, e.g.
`"fuel.feederRoller"` in the Timed version (the `Robot` has a field `fuel`,
which has a field `feederRoller`). To watch another SPARK MAX, add a `.watch`
with its path. The harness finds it even if the variable is `private`.

---

## Part 5: Turn a question into a check

Once you know what *should* happen, make the test **check** it. Then it fails
loudly if anyone breaks it later. The Timed project does this. After writing
the timeline:

```java
expect("feeder", 1.0, -6);    // half a second after the press: spinning up
expect("feeder", 2.0, 9);     // after one second: launching
expect("feeder", 2.8, 0);     // after release: stopped
```

`expect(motor, time, value)` means: "at this time in the scenario, this motor
should have been told this value". If it wasn't, the test fails and tells
you what it got instead.

**Pick times in the middle of a phase**, not right at a change. The exact loop
where a change happens can move by one loop (20 ms) between runs.

---

## Part 6: Use it on your own robot project

1. Copy `SimHarness.java` (unchanged) and `KitBotSimTest.java` into your
   project's `src/test/java/frc/robot/` folder. (WPILib projects are already
   set up to run tests from there.)
2. In `KitBotSimTest.java`, change the paths (`FEEDER`, `DRIVE_L`, ...) to your
   motor variables. For a command-based project, they usually start with
   `m_robotContainer.` and then the subsystem's variable name.
3. Change the scenarios to use your buttons.
4. Run **WPILib: Test Robot Code**.

To try a *teammate's* branch without changing your own work: copy their
branch into a separate folder, add the two files, and run the tests there.
That's how we checked the `rat` branch (see `howto-sim-tests.md` for the
details).

---

## Things that trip people up

- **It can't see wires.** The recording shows what each **CAN ID** was told
  to do. If the robot's motor on CAN 5 is actually the feeder, the simulation
  can't know that. Check wiring with the **REV Hardware Client**: spin each
  CAN ID and see which roller moves.
- **Volts vs. fraction.** Fuel rollers here are in volts; drive motors are
  −1…+1. A drive value of 0.24 after `arcadeDrive(0.5, 0)` is *not* a bug:
  WPILib squares the input (and applies a small deadband) for gentler
  driving.
- **Dashboard values.** The tests use the values the code puts on the dashboard
  at startup. A bug that only shows up after someone types a new number into
  the dashboard won't appear unless your script sets it first, with
  `SmartDashboard.putNumber("name", value);`.
- **One robot per test file.** Each CAN ID can only be opened once, so all the
  scenarios in a file share one robot. That's why every scenario starts with
  `sim.reset()` and `sim.enter(...)`.
- **"The test hangs forever."** Don't change `stepTimingAsync` to `stepTiming`
  in `SimHarness.java`. Each test also has a 60-second limit, so a hang
  fails instead of freezing.
- **Windows says a folder is "in use"** after running tests: a Gradle
  background process is still running. Close VS Code, or run
  `.\gradlew.bat --stop` in the project folder.

---

## Appendix: Drive the simulated robot yourself, with a game controller

The scripted runs above are for *repeatable data*. For *hands-on* testing, you
can run the robot code on your laptop, drive it with a real Xbox controller,
and watch values change live.

**Start it:**

1. Plug in an Xbox controller (USB). Plug it in *before* starting; that
   avoids having to restart the simulator to see it.
2. In 2026 WPILib VS Code: **Ctrl+Shift+P** → **WPILib: Simulate Robot Code**.
3. If it asks which extensions to use, tick **Sim GUI**. (The other option,
   "Sim DriverStation", lets the real FRC Driver Station app connect to the
   simulator. You don't need it to start.)
4. A **Robot Simulation** window opens. Your robot code is now running on
   your laptop.

**Hook up the controller:**

- Find the **System Joysticks** panel: your Xbox controller is listed there.
- Find the **Joysticks** panel: it has numbered slots, **0, 1, 2...** These
  are the Driver Station's USB ports.
- **Drag** your controller from System Joysticks into a slot. In the KitBot:
  - slot **0** = the **driver** (drives with the sticks)
  - slot **1** = the **operator** (bumpers and A run the fuel mechanism)
- Only one controller? Drag it into the slot for the job you want to test.
  You can drag it to the other slot later.
- No controller? The simulator can also use the **keyboard as a joystick**
  (listed as "Keyboard 0" etc. in System Joysticks; the key mapping is in the
  window's DS / keyboard settings). Fine for buttons, clumsy for driving.

**Turn the robot on:**

- In the **Robot State** panel, click **Teleoperated**. (Or **Autonomous** to
  run the auto; **Disabled** to stop.) Nothing moves while Disabled, just like
  a real robot.

**Watch what happens:**

- The **NetworkTables** panel shows the dashboard values. Under
  **SmartDashboard**, the KitBot's tuning values ("Launching feeder roller
  value", ...) are there. **You can edit them** and see the effect, which is
  exactly how tuning works on the real robot. (Try changing "Spin-up feeder
  roller value" in the Classes version: nothing changes. That's journal
  finding 3, a misspelled name in `SpinUp.java`.)
- Simulated motor controllers usually show up in an **Other Devices** panel,
  with their output values. (Panel names can shift a little between WPILib
  years; poke around the menus at the top of the window.)
- For **live graphs**, open **AdvantageScope** (installed with WPILib) and
  connect it to the simulator. It can plot any value on the dashboard over
  time. To plot a motor, have the code publish it, e.g. in `robotPeriodic()`:
  `SmartDashboard.putNumber("feeder volts", ...)`.

**Stop it:** close the simulation window, or press the stop button in VS
Code's debug toolbar.

**Scripted vs. interactive, when to use which:**

| | Scripted (Parts 1–5) | Interactive (this appendix) |
|---|---|---|
| Same result every time | yes | no (it's your thumbs) |
| Exact numbers, every 20 ms | yes (CSV) | only what you publish |
| Can check itself automatically | yes | no |
| Feels like driving the robot | no | yes |
| Good for | answering "what exactly happens when...?", catching regressions | demos, trying controls, live tuning practice |
