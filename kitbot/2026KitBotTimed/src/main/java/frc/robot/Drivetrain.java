// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import static frc.robot.Constants.DriveConstants.*;

import com.revrobotics.spark.SparkBase.PersistMode;
import com.revrobotics.spark.SparkBase.ResetMode;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkMaxConfig;

import edu.wpi.first.wpilibj.drive.DifferentialDrive;

/**
 * The KitBot's drivetrain: four brushed motors on SPARK MAX controllers, two per
 * side, driven as a differential ("tank") drive.
 *
 * <p>This is an ordinary Java class. In the command-based versions the same code
 * lives in {@code CANDriveSubsystem extends SubsystemBase}. The hardware setup is
 * identical; what SubsystemBase adds is <em>ownership</em>: the command
 * scheduler makes sure only one command uses the drivetrain at a time. Here, the
 * only code that calls {@link #arcadeDrive} is {@link Robot}, one call per 20 ms
 * loop, so nothing can conflict.
 */
public class Drivetrain {
  private final SparkMax leftLeader;
  private final SparkMax leftFollower;
  private final SparkMax rightLeader;
  private final SparkMax rightFollower;

  private final DifferentialDrive drive;

  public Drivetrain() {
    // create brushed motors for drive
    leftLeader = new SparkMax(LEFT_LEADER_ID, MotorType.kBrushed);
    leftFollower = new SparkMax(LEFT_FOLLOWER_ID, MotorType.kBrushed);
    rightLeader = new SparkMax(RIGHT_LEADER_ID, MotorType.kBrushed);
    rightFollower = new SparkMax(RIGHT_FOLLOWER_ID, MotorType.kBrushed);

    // Only the two leaders are given to DifferentialDrive; the followers copy
    // their leader inside the SPARK MAX itself (configured below).
    drive = new DifferentialDrive(leftLeader, rightLeader);

    // Set CAN timeout. Parameters are only set once, here at startup, so a long
    // timeout doesn't slow down the robot loop.
    leftLeader.setCANTimeout(250);
    rightLeader.setCANTimeout(250);
    leftFollower.setCANTimeout(250);
    rightFollower.setCANTimeout(250);

    // Voltage compensation makes the robot behave more alike on full and tired
    // batteries; the current limit helps prevent tripping breakers.
    SparkMaxConfig config = new SparkMaxConfig();
    config.voltageCompensation(12);
    config.smartCurrentLimit(DRIVE_MOTOR_CURRENT_LIMIT);

    // Apply the config to each follower, telling it which leader to follow.
    // Reset in case a new controller is swapped in; persist in case a controller
    // reboots after a breaker trip.
    // (REVLib 2026.0.5 marks this configure() overload deprecated; we keep it to
    // match FIRST's KitBot exactly. See the engineering notebook.)
    config.follow(leftLeader);
    leftFollower.configure(config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);
    config.follow(rightLeader);
    rightFollower.configure(config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);

    // Leaders don't follow anyone. The left side is inverted so that a positive
    // value drives both sides forward.
    config.disableFollowerMode();
    rightLeader.configure(config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);
    config.inverted(true);
    leftLeader.configure(config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);
  }

  /**
   * Drive with one "speed" and one "turn" value, each -1.0 to 1.0.
   *
   * <p>Call this <em>every</em> loop, even with zeros. DifferentialDrive has a
   * motor-safety watchdog that stops the motors (and prints "Output not updated
   * often enough") if it isn't called for about 0.1 s.
   *
   * @param xSpeed forward (+) / backward (-)
   * @param zRotation counter-clockwise (+) / clockwise (-)
   */
  public void arcadeDrive(double xSpeed, double zRotation) {
    drive.arcadeDrive(xSpeed, zRotation);
  }

  /** Stop the drivetrain. Same as {@code arcadeDrive(0, 0)}. */
  public void stop() {
    drive.arcadeDrive(0, 0);
  }
}
