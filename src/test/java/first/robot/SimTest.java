package first.robot;

import static org.junit.jupiter.api.Assertions.assertTrue;

import first.robot.Constants.RobotType;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.networktables.NetworkTableInstance;
import org.wpilib.simulation.DriverStationSim;
import org.wpilib.simulation.GamepadSim;
import org.wpilib.simulation.SimHooks;
import org.wpilib.system.RobotController;

/** Shared tools for tests that run a whole robot. Each test class gets its own simulator. */
abstract class SimTest {
  static final NetworkTableInstance robotTables = NetworkTableInstance.getDefault();
  private static final AtomicReference<Throwable> crash = new AtomicReference<>();
  static GamepadSim gamepad;

  static void startRobot(RobotType robotType) {
    startRobot(robotType, Constants.Mode.SIM);
  }

  static void startRobot(RobotType robotType, Constants.Mode hardwareMode) {
    HAL.initialize();
    gamepad = new GamepadSim(0);
    SimHooks.pauseTiming(); // Time only moves when we call runFor
    robotTables.startServer("", "127.0.0.1", "", 15810);

    Thread robotThread =
        new Thread(() -> new Robot(robotType, hardwareMode).startCompetition(), "Robot");
    robotThread.setDaemon(true);
    robotThread.setUncaughtExceptionHandler((thread, error) -> crash.set(error));
    robotThread.start();
    while (!SimHooks.getProgramStarted()) {
      checkForCrash();
      sleep(10);
    }
    DriverStationSim.setDsAttached(true);

    // "Started" is announced just before the first loop. Wait until the loop is really running, or
    // the robot could miss the first button a test presses.
    long deadline = System.nanoTime() + 5_000_000_000L;
    do {
      assertTrue(System.nanoTime() < deadline, "The robot never started its loop");
      runFor(Constants.loopPeriodSecs);
      sleep(20);
    } while (loggerIsBehind());
  }

  static void tuneFromLaptop(String name, double value, BooleanSupplier changed) {
    NetworkTableInstance laptop = NetworkTableInstance.create();
    laptop.startClient("laptop");
    laptop.setServer("127.0.0.1", 15810);
    try {
      var number = laptop.getDoubleTopic("/Tunables/" + name).getEntry(Double.NaN);
      waitFor(() -> !Double.isNaN(number.get()));
      number.set(value);
      waitFor(changed);
      assertTrue(changed.getAsBoolean(), name + " did not change to " + value);
    } finally {
      laptop.close();
    }
  }

  static void setMode(boolean enabled, RobotMode mode) {
    DriverStationSim.setRobotMode(mode);
    DriverStationSim.setEnabled(enabled);
    DriverStationSim.notifyNewData();
  }

  static void selectAuto(String name) {
    for (var option : DriverStationSim.getOpModeOptions()) {
      if (option.name.equals(name)) {
        DriverStationSim.setOpMode(option.id);
        setMode(true, RobotMode.AUTONOMOUS);
        return;
      }
    }
    throw new AssertionError("No auto is named " + name);
  }

  /** Moves simulated time forward, one robot loop at a time. */
  static void runFor(double seconds) {
    for (double time = 0.0; time < seconds; time += Constants.loopPeriodSecs) {
      checkForCrash();
      SimHooks.stepTiming(Constants.loopPeriodSecs);
    }
  }

  private static void checkForCrash() {
    if (crash.get() != null) {
      throw new AssertionError("The robot code crashed", crash.get());
    }
  }

  /** Keeps the robot running until something happens, for up to five real seconds. */
  static void waitFor(BooleanSupplier condition) {
    long deadline = System.nanoTime() + 5_000_000_000L;
    while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
      runFor(Constants.loopPeriodSecs);
      sleep(5);
    }
  }

  static void sleep(long milliseconds) {
    try {
      Thread.sleep(milliseconds);
    } catch (InterruptedException e) {
      throw new AssertionError(e);
    }
  }

  /** The logger runs in the background, so wait until it has published the latest loop. */
  private static void waitForLogger() {
    long deadline = System.nanoTime() + 5_000_000_000L;
    while (loggerIsBehind()) {
      assertTrue(System.nanoTime() < deadline, "The logger stopped publishing");
      sleep(1);
    }
    sleep(20); // The time is published first, so let it finish the rest
  }

  private static boolean loggerIsBehind() {
    long halfLoopNanoseconds = (long) (Constants.loopPeriodSecs * 1e9 / 2.0);
    long latestLoop = RobotController.getMonotonicTime() - halfLoopNanoseconds;
    return robotTables.getEntry("/AdvantageKit/Timestamp").getInteger(0) < latestLoop;
  }

  static double getNumber(String name) {
    waitForLogger();
    return robotTables.getEntry("/AdvantageKit/" + name).getDouble(Double.NaN);
  }

  static Pose2d getPose() {
    waitForLogger();
    return robotTables
        .getStructTopic("/AdvantageKit/RealOutputs/Odometry/Robot", Pose2d.struct)
        .subscribe(Pose2d.ZERO)
        .get();
  }

  /** The red messages a driver would see in AdvantageScope or the dashboard. */
  static String getErrors() {
    getNumber("Timestamp"); // Waits for the logger
    String[] errors =
        robotTables
            .getEntry("/AdvantageKit/RealOutputs/Alerts/errors")
            .getStringArray(new String[] {});
    return String.join(" | ", errors);
  }
}
