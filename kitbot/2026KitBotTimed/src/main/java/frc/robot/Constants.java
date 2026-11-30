// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

/**
 * Robot-wide numbers in one place: CAN IDs, current limits, voltages, timings.
 *
 * <p>DriveConstants, FuelConstants and OperatorConstants are copied unchanged
 * from FIRST's 2026 KitBot, so all three versions of the KitBot (Inline,
 * Classes, Timed) drive the same hardware the same way.
 *
 * <p>AutoConstants is new in this version: the command-based versions write
 * these times inline in their autonomous command, but here the autonomous is a
 * plain timeline, so naming the times makes it easier to read.
 */
public final class Constants {
  public static final class DriveConstants {
    // Motor controller IDs for drivetrain motors
    public static final int LEFT_LEADER_ID = 1;
    public static final int LEFT_FOLLOWER_ID = 2;
    public static final int RIGHT_LEADER_ID = 3;
    public static final int RIGHT_FOLLOWER_ID = 4;

    // Current limit for drivetrain motors. 60A is a reasonable maximum to reduce
    // likelihood of tripping breakers or damaging CIM motors
    public static final int DRIVE_MOTOR_CURRENT_LIMIT = 60;
  }

  public static final class FuelConstants {
    // Motor controller IDs for Fuel Mechanism motors
    public static final int FEEDER_MOTOR_ID = 6;
    public static final int INTAKE_LAUNCHER_MOTOR_ID = 5;

    // Current limit for fuel mechanism motors.
    public static final int FEEDER_MOTOR_CURRENT_LIMIT = 60;
    public static final int LAUNCHER_MOTOR_CURRENT_LIMIT = 60;

    // Voltage values for various fuel operations. These values may need to be tuned
    // based on exact robot construction. See FIRST's KitBot Software Guide.
    public static final double INTAKING_FEEDER_VOLTAGE = -12;
    public static final double INTAKING_INTAKE_VOLTAGE = 10;
    public static final double LAUNCHING_FEEDER_VOLTAGE = 9;
    public static final double LAUNCHING_LAUNCHER_VOLTAGE = 10.6;
    public static final double SPIN_UP_FEEDER_VOLTAGE = -6;
    public static final double SPIN_UP_SECONDS = 1;
  }

  public static final class OperatorConstants {
    // Port constants for driver and operator controllers. These should match the
    // values in the USB tab of the Driver Station software
    public static final int DRIVER_CONTROLLER_PORT = 0;
    public static final int OPERATOR_CONTROLLER_PORT = 1;

    // Joystick values are multiplied by these to keep the robot controllable
    public static final double DRIVE_SCALING = .7;
    public static final double ROTATION_SCALING = .8;
  }

  /**
   * Autonomous timeline, in seconds from the start of autonomous. Matches what
   * FIRST's Inline KitBot autonomous is meant to do: back up briefly, then spin
   * up and launch for the rest of the period.
   */
  public static final class AutoConstants {
    public static final double DRIVE_SPEED = 0.5;
    public static final double DRIVE_SECONDS = 0.25;
    public static final double SPIN_UP_SECONDS = 1;
    public static final double LAUNCH_SECONDS = 9;
  }
}
