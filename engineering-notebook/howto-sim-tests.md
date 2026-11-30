# How to run (and write) the KitBot simulation tests

*Technical notes. For a student-friendly version, see
[howto-simulation-for-students.md](howto-simulation-for-students.md).*

Each KitBot project has `src/test/java/frc/robot/`:

- `SimHarness.java` is identical in all three projects. It drives the real
  `Robot` class the way TimedRobot would (xxxInit once, then xxxPeriodic +
  robotPeriodic every 20 ms), using a simulated Driver Station, simulated Xbox
  controllers (`sim.driver`, `sim.operator`), and a simulated clock. It records
  what each SPARK MAX was last told to do (REV's `SparkMaxSim.getSetpoint()`).
- `KitBotSimTest.java` has the same four scenarios everywhere; only the motor
  field paths differ. The Timed tests **check** intended behavior. The Inline
  and Classes tests only **record** FIRST's behavior.

No robot, controller, or simulator window is needed.

## Run

From WSL (or `.\gradlew.bat test` in PowerShell with `JAVA_HOME` set):

```bash
cd /mnt/c && cmd.exe /c "set JAVA_HOME=C:\Users\Public\wpilib\2026\jdk&& cd /d C:\Users\rob.mackie\Documents\frc_2026\kitbot\2026KitBotTimed && gradlew.bat test --console=plain"
```

`gradlew build` runs the tests too. Then read the timelines:

```
kitbot/<project>/build/sim/autonomous.txt
kitbot/<project>/build/sim/teleop-launch.txt
kitbot/<project>/build/sim/teleop-intake-eject.txt
kitbot/<project>/build/sim/teleop-two-buttons.txt
```

One line per change. Fuel motors are in **volts** (the code uses
`setVoltage`); drive motors are **duty cycle, −1 to 1**.

Compare all three versions of one scenario:
```bash
K=/mnt/c/Users/rob.mackie/Documents/frc_2026/kitbot
for p in Timed Inline Classes; do cat $K/2026KitBot$p/build/sim/autonomous.txt; done
```

Remember to stop the Gradle daemon afterwards (see [howto-build-from-wsl.md](howto-build-from-wsl.md)).

## Write a new scenario

```java
@Test
@Order(5)
void myScenario() throws Exception {
  sim.reset();                              // new recording, clock at 0
  sim.enter(SimHarness.Mode.TELEOP);        // runs teleopInit()
  sim.run(0.5);                             // 25 loops of 20 ms
  sim.operator.setRightBumperButton(true);  // press
  sim.run(1.0);
  sim.operator.setRightBumperButton(false); // release
  sim.run(0.5);
  sim.writeTimeline("my-scenario", "what this shows", Map.of(0.5, "pressed", 1.5, "released"));
  expect("feeder", 1.2, 9);                 // Timed project only: check a setpoint at a time
}
```

To watch another motor, add `.watch("name", "field.path.from.Robot")` in `setUp()`.

## Gotchas (learned the hard way)

- **Use `SimHooks.stepTimingAsync`, not `stepTiming`.** `stepTiming` waits for every
  Notifier to respond. TimedRobot creates one that never responds when a test
  calls the robot's methods directly, so the first version hung forever. The
  `@Timeout(60)` on the test class makes any future hang fail in a minute.
- **One `Robot` per test JVM.** Each CAN ID can only be opened once, so all
  scenarios share one robot (`@BeforeAll`). Each scenario calls `sim.enter(...)`
  to put it in a known mode.
- **Timing can vary by one 20 ms loop between runs.** Check values well inside
  a phase (e.g. 0.5 s after a switch), not at the exact switch time.
- **Dashboard values:** the tests use whatever the code posts at startup, so
  bugs that only appear after someone edits a dashboard value (journal finding
  3) don't show up unless a test sets that value with `SmartDashboard.putNumber`.
- If a test hangs anyway, take a thread dump to see where:
  ```bash
  cd /mnt/c && powershell.exe -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Select ProcessId,CommandLine"
  /mnt/c/Users/Public/wpilib/2026/jdk/bin/jstack.exe <pid>
  ```

## Run the scenarios against someone else's branch (e.g. a student branch)

What we did for the team's `2026FallKitBot` `rat` branch (a Classes-style project):

1. Export the branch into a scratch folder **outside this repo** on the Windows
   drive (Gradle runs from Windows), e.g. `%TEMP%\frc_sim\team-rat`:
   ```bash
   git -C <clone> archive origin/rat | tar x -C /mnt/c/Users/rob.mackie/AppData/Local/Temp/frc_sim/team-rat
   ```
2. Copy in `SimHarness.java` and the **Classes** `KitBotSimTest.java` (same field
   paths, if the students haven't renamed fields).
3. Optional: a hardware-report test that prints each motor object's
   `getDeviceId()`, `configAccessor.getInverted()`, `isFollower()` and
   `configAccessor.getFollowerModeLeaderId()`. This shows which CAN ID plays
   which role, which is what matters when motors spin the wrong way.
4. Run `gradlew.bat test`, then compare `build/sim/*.txt` with the
   FIRST/`main` run.

Remember: the simulation shows what each *CAN ID* is told to do. It cannot see
which physical roller is wired to which CAN ID.
