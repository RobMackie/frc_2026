# Code walkthrough: from the diagrams to the lines of code

*The diagrams in `diagrams/` show relationships and call chains. This page
shows **the shape of the text that creates them**: for each idea, the actual
lines in all three KitBot versions, side by side. Line links open the file on
GitHub at that line.*

*Written 2026-11-30. Code: FIRST's 2026 KitBot (Classes and Inline, unchanged
apart from REVLib/GradleRIO) and our Timed version. Framework behavior
described here was checked against the WPILib 2026.2.1 source.*

**Paths used below:**
- **C** = `kitbot/2026KitBotClasses/src/main/java/frc/robot/`
- **I** = `kitbot/2026KitBotInline/src/main/java/frc/robot/`
- **T** = `kitbot/2026KitBotTimed/src/main/java/frc/robot/`

---

## 0. Where things live

| What | Classes (C) | Inline (I) | Timed (T) |
|---|---|---|---|
| Program start | `Main.java` | `Main.java` | `Main.java` |
| Robot modes + 20 ms loop | `Robot.java` | `Robot.java` | `Robot.java` (**all the behavior is here**) |
| Builds everything, binds buttons | `RobotContainer.java` | `RobotContainer.java` | *(in `Robot.java`)* |
| Hardware + actions | `subsystems/CANDriveSubsystem.java`, `subsystems/CANFuelSubsystem.java` | same names | `Drivetrain.java`, `FuelMechanism.java` |
| Commands | `commands/` (8 classes) | `commands/Autos.java` + factory methods in the subsystems | *(none)* |
| Numbers (CAN IDs, volts) | `Constants.java` | `Constants.java` | `Constants.java` |

**Rule of thumb:** in command-based code, start reading at
`RobotContainer.configureBindings()`. In Timed code, start at
`Robot.teleopPeriodic()`.

---

## 1. Starting up (identical in all three)

[C/Main.java:23](../kitbot/2026KitBotClasses/src/main/java/frc/robot/Main.java#L23)
```java
RobotBase.startRobot(Robot::new);
```

- `Robot::new` is a **method reference**: "here's how to make a Robot". WPILib
  calls it to build the Robot, then runs TimedRobot's loop forever.
- `Robot extends TimedRobot`
  ([C:22](../kitbot/2026KitBotClasses/src/main/java/frc/robot/Robot.java#L22),
  [I:23](../kitbot/2026KitBotInline/src/main/java/frc/robot/Robot.java#L23),
  [T:51](../kitbot/2026KitBotTimed/src/main/java/frc/robot/Robot.java#L51)).
  The *same* base class in all three: every version is "iterative" underneath.

Diagram: `classes-startup-sequence`.

---

## 2. The heartbeat: who runs every 20 ms ④

TimedRobot calls the mode's `xxxPeriodic()`, then `robotPeriodic()`, every
20 ms. What happens next is the biggest difference between the versions.

**Classes / Inline:** one line hands every tick to the scheduler.
[C/Robot.java:62](../kitbot/2026KitBotClasses/src/main/java/frc/robot/Robot.java#L62)
```java
public void robotPeriodic() {
  CommandScheduler.getInstance().run();      // ④ everything command-based happens in here
}
```
`teleopPeriodic()` is empty. Delete line 62 and no button, default command,
or autonomous will ever do anything.

**Timed:** `teleopPeriodic()` *is* the behavior.
[T/Robot.java:143](../kitbot/2026KitBotTimed/src/main/java/frc/robot/Robot.java#L143)
```java
public void teleopPeriodic() {
  drivetrain.arcadeDrive(-driver.getLeftY() * DRIVE_SCALING,
                         -driver.getRightX() * ROTATION_SCALING);
  // ... read buttons, pick one fuel action (section 6)
}
```

Diagrams: `scheduler-tick-sequence` (command-based), `timed-launch-sequence` (Timed).

---

## 3. Who creates and owns the hardware

**Classes / Inline:** `Robot.robotInit()` creates a `RobotContainer`, whose
**fields** create the subsystems and controllers (slightly condensed: the
controller lines are split over two lines in the file).
[C/RobotContainer.java:29](../kitbot/2026KitBotClasses/src/main/java/frc/robot/RobotContainer.java#L29)
```java
private final CANDriveSubsystem driveSubsystem = new CANDriveSubsystem();
private final CANFuelSubsystem fuelSubsystem = new CANFuelSubsystem();
private final CommandXboxController driverController = new CommandXboxController(DRIVER_CONTROLLER_PORT);
private final CommandXboxController operatorController = new CommandXboxController(OPERATOR_CONTROLLER_PORT);
private final SendableChooser<Command> autoChooser = new SendableChooser<>();
```

**Timed:** the Robot's own fields create everything.
[T/Robot.java:53](../kitbot/2026KitBotTimed/src/main/java/frc/robot/Robot.java#L53)
```java
private final Drivetrain drivetrain = new Drivetrain();
private final FuelMechanism fuel = new FuelMechanism();
private final XboxController driver = new XboxController(DRIVER_CONTROLLER_PORT);
private final XboxController operator = new XboxController(OPERATOR_CONTROLLER_PORT);
private final Timer launchTimer = new Timer();
```

- **Java rule:** field initializers like these run *before* the constructor
  body, in the order they're written.
- **The SPARK MAXes are created inside the subsystem / mechanism
  constructors**, with their CAN IDs from `Constants` (e.g.
  `new SparkMax(FEEDER_MOTOR_ID, MotorType.kBrushed)`). The hardware setup
  code is the same in all three versions.

Diagrams: `classes-objects-after-boot`, `timed-objects-after-boot`; ownership arrows (◆) in the class diagrams.

---

## 4. ① Registered: one phrase, `extends SubsystemBase`

[C/subsystems/CANFuelSubsystem.java:17](../kitbot/2026KitBotClasses/src/main/java/frc/robot/subsystems/CANFuelSubsystem.java#L17)
```java
public class CANFuelSubsystem extends SubsystemBase {
```

That's all. `SubsystemBase`'s constructor runs first and registers the
subsystem with the scheduler, so `periodic()` gets called every tick and
commands can require it. There's no "register" call to find in the KitBot
code, because it's inherited.

**Timed:** [T/FuelMechanism.java:43](../kitbot/2026KitBotTimed/src/main/java/frc/robot/FuelMechanism.java#L43)
```java
public class FuelMechanism {          // a plain class: nothing to register with
```

---

## 5. ② Requires: two ways to write it

**Classes:** explicitly, in each command's constructor.
[C/commands/Intake.java:18](../kitbot/2026KitBotClasses/src/main/java/frc/robot/commands/Intake.java#L18)
```java
public Intake(CANFuelSubsystem fuelSystem) {
  addRequirements(fuelSystem);     // ② "I need the fuel subsystem"
  this.fuelSubsystem = fuelSystem;
}
```

**Inline:** implicitly, by asking the subsystem to make the command.
[I/subsystems/CANFuelSubsystem.java:93](../kitbot/2026KitBotInline/src/main/java/frc/robot/subsystems/CANFuelSubsystem.java#L93)
```java
public Command spinUpCommand() {
  return this.run(() -> spinUp());   // ② "this.run" = a command that requires *this* subsystem
}
```

`ballSubsystem.runEnd(...)` in RobotContainer works the same way: calling a
factory **on** a subsystem makes a command that requires it.

**Timed:** no such thing. Nothing can conflict, because only
`teleopPeriodic()` gives orders.

**What forgetting ② looks like:** in Classes, leave out `addRequirements` and
two commands can drive the same motors at once and fight. If it's a default
command, startup fails with *"Default commands must require their subsystem!"*

---

## 6. ③ Bound: what makes a button do something

**Classes:** [C/RobotContainer.java:69](../kitbot/2026KitBotClasses/src/main/java/frc/robot/RobotContainer.java#L69)
```java
operatorController.leftBumper().whileTrue(new Intake(fuelSubsystem));
operatorController.rightBumper().whileTrue(new LaunchSequence(fuelSubsystem));
operatorController.a().whileTrue(new Eject(fuelSubsystem));
```

**Inline:** [I/RobotContainer.java:67](../kitbot/2026KitBotInline/src/main/java/frc/robot/RobotContainer.java#L67)
```java
operatorController.leftBumper()
    .whileTrue(ballSubsystem.runEnd(() -> ballSubsystem.intake(), () -> ballSubsystem.stop()));
operatorController.rightBumper()
    .whileTrue(ballSubsystem.spinUpCommand().withTimeout(SPIN_UP_SECONDS)
        .andThen(ballSubsystem.launchCommand())
        .finallyDo(() -> ballSubsystem.stop()));
operatorController.a()
    .whileTrue(ballSubsystem.runEnd(() -> ballSubsystem.eject(), () -> ballSubsystem.stop()));
```

**How to read one of these lines, left to right:**

| Text | What it builds |
|---|---|
| `operatorController.leftBumper()` | a **Trigger**: "is the left bumper down?", attached to the scheduler |
| `new Intake(fuelSubsystem)` / `ballSubsystem.runEnd(...)` | the **command object** (nothing runs yet) |
| `.whileTrue(...)` | a **binding**: on press → schedule it; on release → cancel it |

These lines run **once**, at startup. After that, the scheduler checks each
binding every tick (see `concepts-bindings-and-scheduling.md`).

**Timed:** the binding *is* the if/else, checked every 20 ms.
[T/Robot.java:151](../kitbot/2026KitBotTimed/src/main/java/frc/robot/Robot.java#L151)
```java
boolean launchHeld = operator.getRightBumperButton();
if (launchHeld && !launchWasHeld) {    // "just pressed" (an edge, like a binding sees)
  launchTimer.restart();
}
launchWasHeld = launchHeld;

if (launchHeld) {
  if (launchTimer.get() < SPIN_UP_SECONDS) { fuel.spinUp(); } else { fuel.launch(); }
} else if (operator.getLeftBumperButton()) {
  fuel.intake();
} else if (operator.getAButton()) {
  fuel.eject();
} else {
  fuel.stop();                          // "nothing held" (section 7)
}
```

**Two behaviors that come from the shape of this text** (both measured in simulation):
- **Two buttons held.** Timed: the first matching `if` wins, so launch beats
  intake and eject. Command-based: each press schedules a command, and the
  newest one interrupts the older one using the same subsystem.
- **Releasing launch while still holding intake.** Timed: the next tick
  reaches `else if (getLeftBumperButton())`, so intake resumes. Command-based:
  `whileTrue` only fires on a *change*, so intake doesn't come back (journal
  finding 6).

Diagrams: `classes-objects-one-command` (③), `classes-launch-sequence-*`, `timed-launch-sequence`.

---

## 7. "When nothing is pressed": default commands vs. the final `else`

**Classes:** [C/RobotContainer.java:82](../kitbot/2026KitBotClasses/src/main/java/frc/robot/RobotContainer.java#L82)
```java
driveSubsystem.setDefaultCommand(new Drive(driveSubsystem, driverController));
fuelSubsystem.setDefaultCommand(fuelSubsystem.run(() -> fuelSubsystem.stop()));
```
The scheduler starts a subsystem's default command whenever no other command
is using that subsystem. The fuel default `stop` is what stops the rollers
after Launch, because `Launch.end()` is empty. That's why the motors stop one
tick (20 ms) after release.

**Inline:** a drive default only. [I/RobotContainer.java:87](../kitbot/2026KitBotInline/src/main/java/frc/robot/RobotContainer.java#L87)
```java
driveSubsystem.setDefaultCommand(
    driveSubsystem.driveArcade(
        () -> -driverController.getLeftY() * DRIVE_SCALING,
        () -> -driverController.getRightX() * ROTATION_SCALING));
```
There's no fuel default. Each fuel command stops the rollers itself, in its
`end` (`runEnd(..., () -> stop())`, `.finallyDo(() -> stop())`), so Inline
stops *at* release, in the same tick.

**Timed:** the final `else { fuel.stop(); }` in section 6.

---

## 8. One behavior, three shapes: "spin up for 1 s, then launch"

**Classes:** three small classes.
[C/commands/LaunchSequence.java:19](../kitbot/2026KitBotClasses/src/main/java/frc/robot/commands/LaunchSequence.java#L19)
```java
public class LaunchSequence extends SequentialCommandGroup {
  public LaunchSequence(CANFuelSubsystem fuelSubsystem) {
    addCommands(
        new SpinUp(fuelSubsystem).withTimeout(FuelConstants.SPIN_UP_SECONDS),
        new Launch(fuelSubsystem));
  }
}
```
Plus `SpinUp.java` and `Launch.java`, each setting the two rollers in `initialize()`.

**Inline:** one expression, read left to right.
```java
ballSubsystem.spinUpCommand()          // a RunCommand: calls spinUp() every tick
    .withTimeout(SPIN_UP_SECONDS)      // ...raced against a 1 s WaitCommand
    .andThen(ballSubsystem.launchCommand())   // then a RunCommand calling launch()
    .finallyDo(() -> ballSubsystem.stop())    // and whenever it ends: stop()
```

**Timed:** a Timer and an `if` (section 6).

All three produce the same voltages (simulation: feeder −6 V for 1 s, then
+9 V; launcher +10.6 V). Diagrams: `classes-launch-timing`, `timed-launch-timing`.

---

## 9. Inside a command: the four lifecycle methods, in text

**Classes** spells all four out. [C/commands/Intake.java:26](../kitbot/2026KitBotClasses/src/main/java/frc/robot/commands/Intake.java#L26)
```java
public void initialize() {             // once, when scheduled
  fuelSubsystem.setIntakeLauncherRoller(SmartDashboard.getNumber("Intaking intake roller value", INTAKING_INTAKE_VOLTAGE));
  fuelSubsystem.setFeederRoller(SmartDashboard.getNumber("Intaking feeder roller value", INTAKING_FEEDER_VOLTAGE));
}
public void execute() { }              // every tick while running (nothing to do here)
public void end(boolean interrupted) { // once, when it stops for any reason
  fuelSubsystem.setIntakeLauncherRoller(0);
  fuelSubsystem.setFeederRoller(0);
}
public boolean isFinished() {          // asked every tick; false = "keep me running"
  return false;
}
```

**Inline** fills them in by choosing a factory method. What each one builds
(checked in WPILib source):

| Factory | Fills in | Finishes by itself? | KitBot use |
|---|---|---|---|
| `run(action)` | `execute()` = action | never | `spinUpCommand()`, `launchCommand()`, `driveArcade(...)` |
| `runOnce(action)` | `initialize()` = action | immediately | Autos' final `stop` |
| `runEnd(run, end)` | `execute()` = run, `end()` = end | never | intake / eject bindings |
| `startEnd(start, end)` | `initialize()` = start, `end()` = end | never | *(not used)* |
| `.withTimeout(s)` | races it against a WaitCommand | after s seconds | spin-up, autos |
| `.andThen(next)` | a SequentialCommandGroup | when the last one does | launch binding |
| `.finallyDo(action)` | adds action to `end()` | (same as the original) | launch binding |

**A shape difference you can see in the voltages:** Classes `Intake` sets the
rollers **once**, in `initialize()`. Inline's
`runEnd(() -> intake(), ...)` calls `intake()` **every tick**, in
`execute()`. Same voltages, but Inline re-reads the dashboard every 20 ms
(so live tuning takes effect while held), while Classes reads it once per
press.

Diagram: `command-lifecycle`.

---

## 10. Autonomous, three ways (and two bugs)

**Classes:** [C/commands/ExampleAuto.java:19](../kitbot/2026KitBotClasses/src/main/java/frc/robot/commands/ExampleAuto.java#L19)
```java
addCommands(
    new AutoDrive(driveSubsystem, 0.5, 0.0).withTimeout(.25),
    new Launch(ballSubsystem).withTimeout(10));    // finding 2: no spin-up first
```

**Inline:** [I/commands/Autos.java:19](../kitbot/2026KitBotInline/src/main/java/frc/robot/commands/Autos.java#L19)
```java
return new SequentialCommandGroup(
    driveSubsystem.driveArcade(() -> 0.5, () -> 0).withTimeout(.25),
    driveSubsystem.driveArcade(() -> 0, () -> 0),  // finding 1: run() never finishes, so the group stops here
    ballSubsystem.spinUpCommand().withTimeout(1),
    ballSubsystem.launchCommand().withTimeout(9),
    ballSubsystem.runOnce(() -> ballSubsystem.stop()));
```
The comment in FIRST's code says that second step "ends immediately", but
`driveArcade` is built with `run(...)`, which **never** finishes (table in
section 9). **Fix (tested in simulation, 2026-11-30):** add
`.withTimeout(0.02)` to that step so it ends after one tick:
```java
driveSubsystem.driveArcade(() -> 0, () -> 0).withTimeout(0.02),
```
The `autonomous` scenario then shows: drive until 0.28 s, spin up at 0.30 s,
launch at 1.30 s, stop at about 10.3 s. *(Good student exercise: make the
change in a copy, re-run the scenario, compare timelines.)*

**Both command-based versions** start the auto the same way.
[C/Robot.java:80](../kitbot/2026KitBotClasses/src/main/java/frc/robot/Robot.java#L80)
```java
public void autonomousInit() {
  m_autonomousCommand = m_robotContainer.getAutonomousCommand();
  if (m_autonomousCommand != null) {
    CommandScheduler.getInstance().schedule(m_autonomousCommand);   // started by code, not a button
  }
}
public void teleopInit() {
  if (m_autonomousCommand != null) {
    m_autonomousCommand.cancel();        // stop the auto if it's still running
  }
}
```
(The chooser that `getAutonomousCommand()` reads is never put on the dashboard:
finding 8.)

**Timed:** a timeline. [T/Robot.java:103](../kitbot/2026KitBotTimed/src/main/java/frc/robot/Robot.java#L103)
```java
double t = autoTimer.get();
if (t < DRIVE_SECONDS) {
  drivetrain.arcadeDrive(DRIVE_SPEED, 0);  fuel.stop();
} else if (t < DRIVE_SECONDS + SPIN_UP_SECONDS) {
  drivetrain.stop();  fuel.spinUp();
} else if (t < DRIVE_SECONDS + SPIN_UP_SECONDS + LAUNCH_SECONDS) {
  drivetrain.stop();  fuel.launch();
} else {
  drivetrain.stop();  fuel.stop();
}
```

---

## 11. Java shapes you'll keep meeting

| Shape | Example | Read it as |
|---|---|---|
| `() -> something()` | `() -> ballSubsystem.stop()` | a **lambda**: "code to run *later*". Nothing happens when this line runs; it's handed to something that calls it later |
| `X::new`, `obj::method` | `Robot::new` | a **method reference**: the same idea, shorter |
| `DoubleSupplier` | `() -> -driverController.getLeftY() * DRIVE_SCALING` | "a way to get a number **each time you ask**". The stick is read every tick, not once |
| `() -> 0.5` | `driveArcade(() -> 0.5, () -> 0)` | a supplier that always gives the same number |
| chaining `a().b().c()` | `.withTimeout(...).andThen(...).finallyDo(...)` | each call returns a new, bigger command built from the previous one |
| `this.run(...)` | inside a subsystem | "a command that requires **this** subsystem" |
| `import static ...Constants.FuelConstants.*;` | then plain `SPIN_UP_SECONDS` | the constant comes from `Constants.FuelConstants` |
| `@Override` | above `initialize()` | "this replaces the parent class's version" |

**The most important one for debugging:** a lambda's body runs **later**, not
when the line is read. In
```java
setDefaultCommand(driveArcade(() -> -driverController.getLeftY(), ...));
```
the joystick is read every 20 ms while the command runs. But
```java
setDefaultCommand(driveArcade(() -> 0, ...));          // fine: always 0
double y = -driverController.getLeftY();               // read ONCE, at startup
setDefaultCommand(driveArcade(() -> y, ...));          // bug: drives with the startup value forever
```

---

## 12. Reading someone else's command-based code: a checklist

When a student says "button X doesn't do anything", search their project for:

| Search for | Finds | Check |
|---|---|---|
| `CommandScheduler.getInstance().run()` | ④ the heartbeat | It's in `robotPeriodic()`, and only once |
| `extends SubsystemBase` | ① every subsystem | The subsystem is actually **created** (a field in RobotContainer) |
| `addRequirements` / `.run(` / `.runEnd(` / `.runOnce(` | ② requirements | Each command requires the subsystem whose motors it moves |
| `.onTrue(` / `.whileTrue(` / `.toggleOnTrue(` | ③ button bindings | The right controller, port and button; the right binding type (`whileTrue` stops on release, `onTrue` doesn't) |
| `setDefaultCommand` | ③ defaults | One per subsystem at most; it requires its subsystem |
| `isFinished` | when commands end | Returns `true` too early (command ends instantly) or never (sequence stalls, like finding 1) |
| `end(boolean interrupted)` | cleanup | Stops the motors, or a default command does |
| `schedule(` / `cancel(` | code that starts/stops commands | Autonomous, mode changes |

Then confirm the behavior in simulation: `howto-simulation-for-students.md`.

**For Timed code**, the checklist is one item: read `teleopPeriodic()` from
top to bottom and ask which branch runs.
