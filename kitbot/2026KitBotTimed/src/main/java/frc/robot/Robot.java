// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import static frc.robot.Constants.AutoConstants.*;
import static frc.robot.Constants.FuelConstants.SPIN_UP_SECONDS;
import static frc.robot.Constants.OperatorConstants.*;

import edu.wpi.first.hal.FRCNetComm.tResourceType;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj.TimedRobot;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.XboxController;

/**
 * The 2026 KitBot written in "timed" (iterative) style: no commands, no
 * scheduler.
 *
 * <p><b>How it runs.</b> {@link Main} starts this class. {@link TimedRobot} then
 * calls the methods below on its own:
 *
 * <ul>
 *   <li>{@code robotInit()}: once, at startup.
 *   <li>{@code xxxInit()}: once, each time the robot enters a mode (disabled,
 *       autonomous, teleop, test).
 *   <li>{@code xxxPeriodic()}: every 20 ms while in that mode, followed by
 *       {@code robotPeriodic()}.
 * </ul>
 *
 * <p>Every 20 ms the periodic method reads the inputs (controllers, timers) and
 * decides what every motor should be doing <em>right now</em>. You can read
 * the whole robot's behavior top to bottom in {@link #teleopPeriodic()} and
 * {@link #autonomousPeriodic()}.
 *
 * <p><b>Compared with the command-based KitBots</b> (same Robot/TimedRobot
 * starting point):
 *
 * <ul>
 *   <li>They declare button-to-action bindings once ({@code whileTrue}) and let
 *       {@code CommandScheduler.run()} carry them out every 20 ms. Here,
 *       teleopPeriodic() checks the buttons itself every 20 ms.
 *   <li>"While held, then stop when released" is a command's {@code end()} or a
 *       default command. Here, it's the final {@code else} branch.
 *   <li>"Spin up for 1 second, then launch" is a two-step command sequence.
 *       Here, it's a Timer started when the button is pressed.
 *   <li>Autonomous is a command sequence there; a timeline on a Timer here.
 * </ul>
 */
public class Robot extends TimedRobot {
  // The hardware (the command-based versions call these "subsystems").
  private final Drivetrain drivetrain = new Drivetrain();
  private final FuelMechanism fuel = new FuelMechanism();

  // The controllers. Ports must match the Driver Station's USB tab.
  private final XboxController driver = new XboxController(DRIVER_CONTROLLER_PORT);
  private final XboxController operator = new XboxController(OPERATOR_CONTROLLER_PORT);

  // Teleop launch: how long the launch button has been held.
  private final Timer launchTimer = new Timer();
  private boolean launchWasHeld = false;

  // Autonomous: time since autonomous started.
  private final Timer autoTimer = new Timer();

  @Override
  public void robotInit() {
    // Used by FIRST to track usage of KitBot code, please do not remove.
    HAL.report(tResourceType.kResourceType_Framework, 10);
  }

  /** Runs every 20 ms in every mode, after the mode's own periodic method. */
  @Override
  public void robotPeriodic() {
    // Nothing needed. (The command-based versions run the scheduler here.)
  }

  // ---------------------------------------------------------------- disabled

  @Override
  public void disabledInit() {
    // The robot's outputs are already off while disabled; this just makes sure
    // the rollers don't resume their last voltage when the robot is re-enabled.
    fuel.stop();
  }

  @Override
  public void disabledPeriodic() {}

  // -------------------------------------------------------------- autonomous

  @Override
  public void autonomousInit() {
    autoTimer.restart(); // reset to 0 and start counting
  }

  /**
   * A simple timeline: back up, then spin up, then launch, then stop. Each
   * branch sets every motor, every loop.
   */
  @Override
  public void autonomousPeriodic() {
    double t = autoTimer.get();

    if (t < DRIVE_SECONDS) {
      drivetrain.arcadeDrive(DRIVE_SPEED, 0);
      fuel.stop();
    } else if (t < DRIVE_SECONDS + SPIN_UP_SECONDS) {
      drivetrain.stop();
      fuel.spinUp();
    } else if (t < DRIVE_SECONDS + SPIN_UP_SECONDS + LAUNCH_SECONDS) {
      drivetrain.stop();
      fuel.launch();
    } else {
      drivetrain.stop();
      fuel.stop();
    }
  }

  // ------------------------------------------------------------------ teleop

  @Override
  public void teleopInit() {
    launchWasHeld = false;
    fuel.stop();
  }

  /**
   * The whole driver/operator interface, checked every 20 ms.
   *
   * <p>Driver: left stick Y = forward/back, right stick X = turn.
   *
   * <p>Operator, while held: right bumper = spin up, then launch; left bumper =
   * intake; A = eject. Nothing held = stop.
   *
   * <p>If more than one is held, the first match in the if/else chain wins
   * (launch, then intake, then eject). The command-based versions behave
   * differently: whichever button was pressed <em>most recently</em> takes over,
   * because each new command interrupts the one using the same subsystem.
   */
  @Override
  public void teleopPeriodic() {
    // Drive. Pushing a stick forward gives a negative Y, so negate it; negate X
    // so that stick-right turns the robot right (clockwise).
    drivetrain.arcadeDrive(
        -driver.getLeftY() * DRIVE_SCALING,
        -driver.getRightX() * ROTATION_SCALING);

    // Fuel. Start the launch timer at the moment the button goes down.
    boolean launchHeld = operator.getRightBumperButton();
    if (launchHeld && !launchWasHeld) {
      launchTimer.restart();
    }
    launchWasHeld = launchHeld;

    if (launchHeld) {
      if (launchTimer.get() < SPIN_UP_SECONDS) {
        fuel.spinUp();
      } else {
        fuel.launch();
      }
    } else if (operator.getLeftBumperButton()) {
      fuel.intake();
    } else if (operator.getAButton()) {
      fuel.eject();
    } else {
      fuel.stop();
    }
  }

  // -------------------------------------------------------------------- test

  @Override
  public void testInit() {
    fuel.stop();
  }

  @Override
  public void testPeriodic() {}

  // -------------------------------------------------------------- simulation

  @Override
  public void simulationInit() {}

  @Override
  public void simulationPeriodic() {}
}
