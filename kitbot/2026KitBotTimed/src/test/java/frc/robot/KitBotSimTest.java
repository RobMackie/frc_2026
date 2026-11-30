// Simulation tests for the 2026 KitBot. The scenarios are identical in all
// three projects (Timed, Inline, Classes); only the motor field paths differ.
// Each scenario writes a timeline to build/sim/<scenario>.txt.

package frc.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Timeout;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Timeout(60) // seconds per test; a hang fails fast instead of running forever
class KitBotSimTest {
  static final String VERSION = "Timed";

  // Where the four motors live, as field paths from the Robot object.
  static final String FEEDER = "fuel.feederRoller";
  static final String LAUNCHER = "fuel.intakeLauncherRoller";
  static final String DRIVE_L = "drivetrain.leftLeader";
  static final String DRIVE_R = "drivetrain.rightLeader";

  static SimHarness sim;

  @BeforeAll
  static void setUp() {
    SimHarness.initHal();
    Robot robot = new Robot(); // one Robot per JVM: each CAN ID can be opened only once
    robot.robotInit();
    sim = new SimHarness(robot)
        .watch("feeder", FEEDER)
        .watch("launcher", LAUNCHER)
        .watch("driveL", DRIVE_L)
        .watch("driveR", DRIVE_R);
  }

  @Test
  @Order(1)
  void autonomous() throws Exception {
    sim.reset();
    sim.enter(SimHarness.Mode.AUTONOMOUS);
    sim.run(15.0);
    sim.writeTimeline("autonomous", VERSION + ": 15 s of autonomous", Map.of(0.0, "autonomousInit"));

    // Drive (0.5 in, about 0.24 out: DifferentialDrive's deadband + squaring), fuel off
    assertTrue(sim.at("driveL", 0.1) > 0.2, "drives forward first");
    expect("feeder", 0.1, 0);
    // Spin up: feeder backward, launcher on
    expect("driveL", 0.6, 0);
    expect("feeder", 0.6, -6);
    expect("launcher", 0.6, 10.6);
    // Launch: feeder reverses to push fuel into the launcher
    expect("feeder", 5.0, 9);
    expect("launcher", 5.0, 10.6);
    // Done: everything off
    expect("feeder", 12.0, 0);
    expect("launcher", 12.0, 0);
  }

  /** Assert a motor's setpoint at time t (seconds into the scenario). */
  static void expect(String motor, double t, double expected) {
    assertEquals(expected, sim.at(motor, t), 0.01, motor + " at t=" + t + " s");
  }

  @Test
  @Order(2)
  void teleopHoldLaunch() throws Exception {
    sim.reset();
    sim.enter(SimHarness.Mode.TELEOP);
    sim.run(0.5);
    sim.operator.setRightBumperButton(true);
    sim.run(2.0);
    sim.operator.setRightBumperButton(false);
    sim.run(0.5);
    sim.writeTimeline("teleop-launch", VERSION + ": hold right bumper (launch) 2 s",
        Map.of(0.5, "right bumper DOWN", 2.5, "right bumper UP"));

    expect("feeder", 0.3, 0);     // nothing pressed yet
    expect("feeder", 1.0, -6);    // spinning up
    expect("launcher", 1.0, 10.6);
    expect("feeder", 2.0, 9);     // launching (after SPIN_UP_SECONDS)
    expect("launcher", 2.0, 10.6);
    expect("feeder", 2.8, 0);     // released: stopped
    expect("launcher", 2.8, 0);
  }

  @Test
  @Order(3)
  void teleopIntakeThenEject() throws Exception {
    sim.reset();
    sim.enter(SimHarness.Mode.TELEOP);
    sim.run(0.2);
    sim.operator.setLeftBumperButton(true);
    sim.run(0.5);
    sim.operator.setLeftBumperButton(false);
    sim.run(0.3);
    sim.operator.setAButton(true);
    sim.run(0.5);
    sim.operator.setAButton(false);
    sim.run(0.3);
    sim.writeTimeline("teleop-intake-eject", VERSION + ": hold left bumper (intake) 0.5 s, then A (eject) 0.5 s",
        Map.of(0.2, "left bumper DOWN", 0.7, "left bumper UP", 1.0, "A DOWN", 1.5, "A UP"));

    expect("feeder", 0.4, -12);   // intake
    expect("launcher", 0.4, 10);
    expect("feeder", 0.8, 0);     // released
    expect("feeder", 1.2, 12);    // eject = intake reversed
    expect("launcher", 1.2, -10);
    expect("feeder", 1.7, 0);
    expect("launcher", 1.7, 0);
  }

  @Test
  @Order(4)
  void teleopTwoButtons() throws Exception {
    sim.reset();
    sim.enter(SimHarness.Mode.TELEOP);
    sim.run(0.2);
    sim.operator.setLeftBumperButton(true);   // intake...
    sim.run(0.5);
    sim.operator.setRightBumperButton(true);  // ...then also launch, both held
    sim.run(0.5);
    sim.operator.setRightBumperButton(false); // let go of launch, intake still held
    sim.run(0.5);
    sim.operator.setLeftBumperButton(false);
    sim.run(0.3);
    sim.writeTimeline("teleop-two-buttons", VERSION + ": hold intake, add launch, release launch, release intake",
        Map.of(0.2, "left bumper DOWN", 0.7, "right bumper DOWN (both held)", 1.2, "right bumper UP", 1.7, "left bumper UP"));

    // Timed version: fixed priority, launch beats intake while both are held,
    // and intake comes back as soon as launch is released.
    expect("feeder", 0.5, -12);   // intake
    expect("feeder", 0.9, -6);    // both held: launch (spin-up) wins
    expect("feeder", 1.4, -12);   // launch released: back to intake
    expect("feeder", 1.9, 0);
  }

  // The example scenario from engineering-notebook/howto-simulation-for-students.md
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
}
