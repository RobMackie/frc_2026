// Simulation test harness for the 2026 KitBot projects (Timed, Inline, Classes).
// The same file is copied into each project's src/test/java/frc/robot/.
//
// It drives the project's real Robot class the way TimedRobot would (xxxInit()
// once, then xxxPeriodic() + robotPeriodic() every 20 ms), with:
//   - a simulated Driver Station (enabled/disabled, auto/teleop),
//   - simulated Xbox controller buttons,
//   - a simulated clock that advances exactly 20 ms per loop,
// and records what each SPARK MAX was last told to do, using REV's SparkMaxSim.
// Nothing in the robot code is changed; motors are found by reflection.

package frc.robot;

import com.revrobotics.sim.SparkMaxSim;
import com.revrobotics.spark.SparkMax;
import edu.wpi.first.hal.HAL;
import edu.wpi.first.math.system.plant.DCMotor;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.TimedRobot;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import edu.wpi.first.wpilibj.simulation.SimHooks;
import edu.wpi.first.wpilibj.simulation.XboxControllerSim;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class SimHarness {
  static final double LOOP_SECONDS = 0.02;

  enum Mode { DISABLED, AUTONOMOUS, TELEOP }

  /** One recorded loop: time since the scenario started, and each motor's setpoint. */
  record Sample(double t, Map<String, Double> setpoints) {
    double get(String motor) {
      return setpoints.get(motor);
    }
  }

  private final TimedRobot robot;
  private final Map<String, SparkMaxSim> motors = new LinkedHashMap<>();
  final XboxControllerSim driver = new XboxControllerSim(0);
  final XboxControllerSim operator = new XboxControllerSim(1);

  private final List<Sample> samples = new ArrayList<>();
  private double scenarioTime = 0;
  private Mode mode = Mode.DISABLED;

  /** Call once per JVM before creating the Robot. */
  static void initHal() {
    if (!HAL.initialize(500, 0)) {
      throw new IllegalStateException("HAL failed to initialize");
    }
    SimHooks.pauseTiming();
    DriverStationSim.resetData();
    DriverStationSim.setDsAttached(true);
    setDriverStation(Mode.DISABLED);
  }

  SimHarness(TimedRobot robot) {
    this.robot = robot;
  }

  /**
   * Watch a motor. {@code path} is a dotted list of field names starting from
   * the Robot object, e.g. "m_robotContainer.ballSubsystem.feederRoller".
   */
  SimHarness watch(String name, String path) {
    SparkMax spark = (SparkMax) readPath(robot, path);
    motors.put(name, new SparkMaxSim(spark, DCMotor.getCIM(1)));
    return this;
  }

  /** Switch mode the way the robot would see it: the matching xxxInit() runs once. */
  void enter(Mode newMode) {
    if (mode != Mode.DISABLED && newMode != mode) {
      setDriverStation(Mode.DISABLED);
      robot.disabledInit();
    }
    setDriverStation(newMode);
    switch (newMode) {
      case DISABLED -> robot.disabledInit();
      case AUTONOMOUS -> robot.autonomousInit();
      case TELEOP -> robot.teleopInit();
    }
    mode = newMode;
  }

  /** Run the robot for {@code seconds}, one 20 ms loop at a time, recording every loop. */
  void run(double seconds) {
    int loops = (int) Math.round(seconds / LOOP_SECONDS);
    for (int i = 0; i < loops; i++) {
      DriverStationSim.notifyNewData();
      DriverStation.refreshData(); // TimedRobot does this at the start of every loop
      switch (mode) {
        case DISABLED -> robot.disabledPeriodic();
        case AUTONOMOUS -> robot.autonomousPeriodic();
        case TELEOP -> robot.teleopPeriodic();
      }
      robot.robotPeriodic(); // the command-based versions run the scheduler here
      record();
      // stepTimingAsync, not stepTiming: stepTiming waits for every Notifier to
      // respond, and TimedRobot's own Notifier never will, because we call the
      // robot's methods ourselves instead of running its loop. (That hung the
      // first attempt.)
      SimHooks.stepTimingAsync(LOOP_SECONDS);
      scenarioTime += LOOP_SECONDS;
    }
  }

  /** Setpoint of a motor at (the loop nearest) time t into the scenario. */
  double at(String motor, double t) {
    int i = (int) Math.round(t / LOOP_SECONDS);
    return samples.get(Math.min(i, samples.size() - 1)).get(motor);
  }

  List<Sample> samples() {
    return samples;
  }

  /** Start a new scenario: clears the recording and the scenario clock. */
  void reset() {
    samples.clear();
    scenarioTime = 0;
  }

  /**
   * Write the timeline to build/sim/&lt;name&gt;.txt: one line each time any motor's
   * setpoint changes, plus any notes (e.g. button presses).
   */
  void writeTimeline(String name, String title, Map<Double, String> notes) throws IOException {
    Path dir = Path.of("build", "sim");
    Files.createDirectories(dir);
    try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(dir.resolve(name + ".txt")))) {
      out.println("# " + title);
      out.println("# One line per change. Setpoints as reported by SparkMaxSim.getSetpoint().");
      StringBuilder header = new StringBuilder(String.format("%8s", "t (s)"));
      motors.keySet().forEach(m -> header.append(String.format("  %9s", m)));
      out.println(header.append("   note"));
      Map<String, Double> last = null;
      for (Sample s : samples) {
        String note = notes.getOrDefault(round(s.t()), "");
        if (!s.setpoints().equals(last) || !note.isEmpty()) {
          StringBuilder line = new StringBuilder(String.format("%8.2f", s.t()));
          s.setpoints().values().forEach(v -> line.append(String.format("  %9.2f", v)));
          out.println(line.append("   ").append(note).toString().stripTrailing());
          last = s.setpoints();
        }
      }
      Sample end = samples.get(samples.size() - 1);
      out.printf("%8.2f  (end)%n", end.t());
    }
    writeCsv(name, notes);
  }

  /**
   * Write every loop (one row per 20 ms) to build/sim/&lt;name&gt;.csv, for
   * spreadsheets and charts: columns t_s, one per watched motor, and note.
   */
  void writeCsv(String name, Map<Double, String> notes) throws IOException {
    Path dir = Path.of("build", "sim");
    Files.createDirectories(dir);
    try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(dir.resolve(name + ".csv")))) {
      out.println("t_s," + String.join(",", motors.keySet()) + ",note");
      for (Sample s : samples) {
        StringBuilder row = new StringBuilder(String.format("%.2f", s.t()));
        s.setpoints().values().forEach(v -> row.append(',').append(v));
        String note = notes.getOrDefault(round(s.t()), "");
        out.println(row.append(',').append(note.replace(',', ';')));
      }
    }
  }

  static double round(double t) {
    return Math.round(t * 100) / 100.0;
  }

  // ------------------------------------------------------------------ private

  private void record() {
    Map<String, Double> values = new LinkedHashMap<>();
    motors.forEach((name, sim) -> values.put(name, round(sim.getSetpoint())));
    samples.add(new Sample(round(scenarioTime), values));
  }

  private static void setDriverStation(Mode m) {
    DriverStationSim.setEnabled(m != Mode.DISABLED);
    DriverStationSim.setAutonomous(m == Mode.AUTONOMOUS);
    DriverStationSim.notifyNewData();
    DriverStation.refreshData();
  }

  private static Object readPath(Object root, String path) {
    Object current = root;
    for (String name : path.split("\\.")) {
      current = readField(current, name);
    }
    return current;
  }

  private static Object readField(Object obj, String name) {
    for (Class<?> c = obj.getClass(); c != null; c = c.getSuperclass()) {
      try {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(obj);
      } catch (NoSuchFieldException e) {
        // try the superclass
      } catch (IllegalAccessException e) {
        throw new IllegalStateException(e);
      }
    }
    throw new IllegalArgumentException("No field '" + name + "' on " + obj.getClass().getName());
  }
}
