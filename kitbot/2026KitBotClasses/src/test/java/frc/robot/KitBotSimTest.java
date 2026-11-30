// Simulation tests for the 2026 KitBot. The scenarios are identical in all
// three projects (Timed, Inline, Classes); only the motor field paths differ.
// Each scenario writes a timeline to build/sim/<scenario>.txt.
//
// In this project (FIRST's code) these are "characterization" tests: they
// record what the code actually does and don't judge it, so they pass as long
// as the scenarios run. Compare the timelines with the Timed project's, whose
// tests do check the intended behavior.

package frc.robot;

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
  static final String VERSION = "Classes";

  // Where the four motors live, as field paths from the Robot object.
  static final String FEEDER = "m_robotContainer.fuelSubsystem.feederRoller";
  static final String LAUNCHER = "m_robotContainer.fuelSubsystem.intakeLauncherRoller";
  static final String DRIVE_L = "m_robotContainer.driveSubsystem.leftLeader";
  static final String DRIVE_R = "m_robotContainer.driveSubsystem.rightLeader";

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
