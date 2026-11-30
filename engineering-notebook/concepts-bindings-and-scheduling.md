# Concepts: bindings, and how the scheduler decides what runs

*Written 2026-11-29 for the mentor; checked against WPILib 2026.2.1 source
(`wpilibNewCommands-java-2026.2.1-sources.jar`). Pairs with
`diagrams/classes-objects-one-command.puml`.*

## The short answer

**The scheduler watches the button and starts the command.** The command does
not watch the button. A command is passive: until the scheduler starts it,
none of its code runs.

Every 20 ms, `CommandScheduler.run()` checks each binding. When a bound
button *changes* (pressed or released), the binding tells the scheduler to
start or cancel the command. The command's own methods (`initialize`,
`execute`, `isFinished`, `end`) are only ever called by the scheduler.

## What a binding line actually builds

```java
operatorController.leftBumper().whileTrue(new Intake(fuelSubsystem));
```

1. `operatorController.leftBumper()` makes a **Trigger**: a wrapper around a
   true/false question, here "is the operator's left bumper down right now?".
   It's attached to the scheduler's **default button loop** (an `EventLoop`).
   Nothing is checked yet.
2. `new Intake(fuelSubsystem)` makes the **command object**. Nothing runs yet.
3. `.whileTrue(command)` adds a **binding** to that loop: a tiny object that
   remembers the button's value from the previous check and runs a rule when
   the value changes. From the WPILib source:

   ```java
   // Trigger.addBinding: one of these per binding, kept in the button loop
   private boolean m_previous = m_condition.getAsBoolean();
   public void run() {
     boolean current = m_condition.getAsBoolean();
     body.run(m_previous, current);   // the rule, e.g. whileTrue's below
     m_previous = current;
   }

   // Trigger.whileTrue: the rule
   if (!previous && current) {
     CommandScheduler.getInstance().schedule(command);   // just pressed
   } else if (previous && !current) {
     command.cancel();                                    // just released
   }
   ```

So a binding is **edge-triggered**: it acts on the *change*, not on the
button being held. Holding the button does nothing after the first tick.

## The binding types (2026)

| Method | On press (false → true) | On release (true → false) |
|---|---|---|
| `onTrue(cmd)` | start | (nothing; runs until it finishes or is interrupted) |
| `onFalse(cmd)` | (nothing) | start |
| `whileTrue(cmd)` | start | cancel |
| `whileFalse(cmd)` | cancel | start |
| `toggleOnTrue(cmd)` | start if not running, cancel if running | (nothing) |
| `toggleOnFalse(cmd)` | (nothing) | start/cancel toggle |
| `onChange(cmd)` | start | start |

A Trigger can wrap **any** true/false condition, not just a button:
`new Trigger(() -> beamBreak.get()).onTrue(...)`, or combine them:
`a.and(b)`, `a.negate()`, `a.debounce(0.1)`.

## One tick of `CommandScheduler.run()`, in order

1. Call every registered subsystem's `periodic()`.
2. **Poll the button loop**: run every binding (above). A binding that fires
   calls `schedule(cmd)` or `cmd.cancel()`.
3. For every running command: `execute()`, then `isFinished()`; if it
   returns true, `end(false)` and remove it.
4. Apply any schedules/cancels that were requested during step 3.
5. For every registered subsystem that no running command requires, start
   its **default command** (if it has one).

## What `schedule(cmd)` does

1. If the robot is disabled (and the command doesn't run when disabled), or
   it's already running: do nothing.
2. If none of its required subsystems are in use: start it.
3. If one is in use: **interrupt** the command using it (that command's
   `end(true)` runs), then start the new one. (Unless the running command
   was made non-interruptible, in which case the new one is ignored.)
4. "Start" = call `initialize()` **right away**, mark its subsystems as in
   use, and add it to the running list. Its first `execute()` happens in step
   3 of the same tick.

## Four ways a command gets started

1. **A binding fires** (button or other Trigger changes). The normal teleop way.
2. **Default command**: the scheduler starts it whenever its subsystem is
   free (step 5). That's how `Drive` runs all through teleop, and how the
   Classes fuel `stop` command takes over after a release.
3. **Code calls `schedule()` directly**: e.g. `Robot.autonomousInit()`
   schedules the chosen autonomous command.
4. **Inside a command group**: `SequentialCommandGroup` etc. run their child
   commands themselves (calling the children's initialize/execute/end). The
   scheduler only sees the group.

## The exception: commands that read inputs themselves

Some commands *do* read a controller, but only **while they are running**,
inside `execute()`. `Drive` reads the joystick axes every tick. It isn't
started by the joysticks: it's the drivetrain's default command, so it's
always running unless something else needs the drivetrain. Rule of thumb:
**buttons start and stop commands (via bindings); axes are read by commands
that are already running.**

## Why the held intake button doesn't come back (journal finding 6)

1. Left bumper pressed → binding: `schedule(Intake)`. Intake runs.
2. Right bumper pressed → binding: `schedule(LaunchSequence)`. It needs
   `fuelSubsystem`, which Intake is using, so **Intake is interrupted**
   (`end(true)`).
3. Right bumper released → binding: `LaunchSequence.cancel()`.
4. Left bumper is still held, but its binding only acts on a *change*, and
   it hasn't changed. Nothing restarts Intake. (In Classes, the fuel default
   command `stop` starts instead.)

To get "intake resumes", a team could use `onTrue`/`onFalse` pairs, add a
Trigger for "intake held and launch not held", or have the launch command
reschedule intake when it ends.

## What changed since ~2019 (for mentors who learned the old framework)

From memory, not checked against source (the old classes are gone from 2026):

- The old framework (`edu.wpi.first.wpilibj.command`) had `whenPressed`,
  `whileHeld`, `whenReleased`, `toggleWhenPressed`. Old `whileHeld`
  **re-started the command every loop** while the button was held. So under
  the old framework, the held intake *would* have resumed after launch.
- 2020 introduced the current framework (`wpilibj2.command`), with names like
  `whenActive`, `whileActiveContinuous` (re-start every loop) and
  `whileActiveOnce` (start once).
- 2023 renamed them: `onTrue`, `whileTrue` (= the old `whileActiveOnce`,
  start once), `toggleOnTrue`. The "re-start every loop" variant was removed.
