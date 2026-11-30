// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import static frc.robot.Constants.FuelConstants.*;

import com.revrobotics.spark.SparkBase.PersistMode;
import com.revrobotics.spark.SparkBase.ResetMode;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkMaxConfig;

import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;

/**
 * The KitBot's fuel mechanism: two rollers that together intake, eject, and
 * launch fuel.
 *
 * <ul>
 *   <li><b>intake/launcher roller</b> (CAN {@value Constants.FuelConstants#INTAKE_LAUNCHER_MOTOR_ID}):
 *       pulls fuel in, and is also the launcher wheel.
 *   <li><b>feeder roller</b> (CAN {@value Constants.FuelConstants#FEEDER_MOTOR_ID}):
 *       moves fuel between the intake and the launcher.
 * </ul>
 *
 * <p>Each action (intake, eject, spinUp, launch, stop) just sets both rollers'
 * voltages. A SPARK MAX keeps applying the last voltage it was given until it's
 * told something else, so these only need to be called when the wanted action
 * changes. {@link Robot} calls one of them every loop anyway, which is simpler
 * and does no harm.
 *
 * <p>In the command-based versions this is {@code CANFuelSubsystem extends
 * SubsystemBase}, and the same actions are wrapped in commands (Inline:
 * {@code runEnd(...)}; Classes: {@code Intake}, {@code Launch}, ... classes).
 *
 * <p><b>Tuning:</b> each voltage is put on the dashboard at startup and read
 * back from it each time it's used, so it can be tuned live without
 * redeploying. Put the tuned numbers into {@link Constants} afterwards. The
 * dashboard values reset to the Constants every time the robot code starts.
 */
public class FuelMechanism {
  // Dashboard names. Defined once and used for both put and get, so a typo
  // can't make a get() read a name that was never put. (FIRST's Inline eject()
  // and Classes SpinUp each have that bug; see the engineering notebook.)
  private static final String INTAKING_FEEDER_KEY = "Intaking feeder roller value";
  private static final String INTAKING_INTAKE_KEY = "Intaking intake roller value";
  private static final String LAUNCHING_FEEDER_KEY = "Launching feeder roller value";
  private static final String LAUNCHING_LAUNCHER_KEY = "Launching launcher roller value";
  private static final String SPIN_UP_FEEDER_KEY = "Spin-up feeder roller value";

  private final SparkMax feederRoller;
  private final SparkMax intakeLauncherRoller;

  public FuelMechanism() {
    intakeLauncherRoller = new SparkMax(INTAKE_LAUNCHER_MOTOR_ID, MotorType.kBrushed);
    feederRoller = new SparkMax(FEEDER_MOTOR_ID, MotorType.kBrushed);

    // Put the default voltages on the dashboard for live tuning.
    SmartDashboard.putNumber(INTAKING_FEEDER_KEY, INTAKING_FEEDER_VOLTAGE);
    SmartDashboard.putNumber(INTAKING_INTAKE_KEY, INTAKING_INTAKE_VOLTAGE);
    SmartDashboard.putNumber(LAUNCHING_FEEDER_KEY, LAUNCHING_FEEDER_VOLTAGE);
    SmartDashboard.putNumber(LAUNCHING_LAUNCHER_KEY, LAUNCHING_LAUNCHER_VOLTAGE);
    SmartDashboard.putNumber(SPIN_UP_FEEDER_KEY, SPIN_UP_FEEDER_VOLTAGE);

    // Feeder: current limit only.
    SparkMaxConfig feederConfig = new SparkMaxConfig();
    feederConfig.smartCurrentLimit(FEEDER_MOTOR_CURRENT_LIMIT);
    feederRoller.configure(feederConfig, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);

    // Intake/launcher: current limit, and inverted so that positive voltage both
    // intakes and launches.
    // NOTE: settings like inverted(true) belong to this Java object, which is
    // tied to a CAN ID. If the IDs in Constants are swapped, the inversion moves
    // to the other physical motor too.
    SparkMaxConfig launcherConfig = new SparkMaxConfig();
    launcherConfig.inverted(true);
    launcherConfig.smartCurrentLimit(LAUNCHER_MOTOR_CURRENT_LIMIT);
    intakeLauncherRoller.configure(launcherConfig, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);
  }

  /** Pull fuel in: intake roller forward, feeder pulling fuel inward. */
  public void intake() {
    feederRoller.setVoltage(SmartDashboard.getNumber(INTAKING_FEEDER_KEY, INTAKING_FEEDER_VOLTAGE));
    intakeLauncherRoller.setVoltage(SmartDashboard.getNumber(INTAKING_INTAKE_KEY, INTAKING_INTAKE_VOLTAGE));
  }

  /** Push fuel back out the intake: the intake voltages, reversed. */
  public void eject() {
    feederRoller.setVoltage(-SmartDashboard.getNumber(INTAKING_FEEDER_KEY, INTAKING_FEEDER_VOLTAGE));
    intakeLauncherRoller.setVoltage(-SmartDashboard.getNumber(INTAKING_INTAKE_KEY, INTAKING_INTAKE_VOLTAGE));
  }

  /**
   * Get the launcher wheel up to speed before launching. The feeder runs
   * <em>backward</em> to hold fuel away from the wheel until it's ready.
   */
  public void spinUp() {
    feederRoller.setVoltage(SmartDashboard.getNumber(SPIN_UP_FEEDER_KEY, SPIN_UP_FEEDER_VOLTAGE));
    intakeLauncherRoller.setVoltage(SmartDashboard.getNumber(LAUNCHING_LAUNCHER_KEY, LAUNCHING_LAUNCHER_VOLTAGE));
  }

  /**
   * Launch: the launcher keeps spinning and the feeder <em>reverses</em> to push
   * fuel into it. (So going from spinUp() to launch(), the feeder changes
   * direction on purpose.)
   */
  public void launch() {
    feederRoller.setVoltage(SmartDashboard.getNumber(LAUNCHING_FEEDER_KEY, LAUNCHING_FEEDER_VOLTAGE));
    intakeLauncherRoller.setVoltage(SmartDashboard.getNumber(LAUNCHING_LAUNCHER_KEY, LAUNCHING_LAUNCHER_VOLTAGE));
  }

  /** Stop both rollers. */
  public void stop() {
    feederRoller.set(0);
    intakeLauncherRoller.set(0);
  }
}
