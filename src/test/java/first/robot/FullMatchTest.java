package first.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import first.robot.Constants.Mode;
import first.robot.Constants.RobotType;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.hal.AllianceStationID;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.simulation.DriverStationSim;

/**
 * Plays whole matches with the real motor code, pressing random buttons. It is slow, so it only
 * runs when you ask for it: <code>FULL_MATCHES=3 ./gradlew test --tests "*FullMatchTest"</code>
 */
class FullMatchTest extends SimTest {
  private static final int MATCHES =
      Integer.parseInt(System.getenv().getOrDefault("FULL_MATCHES", "0"));

  private static SimulatedHardware hardware;

  // How long each loop really took on this computer. A robot will be slower.
  private static int loops = 0;
  private static int slowLoops = 0;
  private static double slowestLoopMs = 0.0;

  @BeforeAll
  static void start() {
    assumeTrue(MATCHES > 0, "Set FULL_MATCHES to run this");
    System.setProperty("useRealGains", "true");
    startRobot(RobotType.BIG_DUMPER, Mode.REAL);
    hardware = new SimulatedHardware();
    hardware.showThatSteeringWorks();
  }

  @Test
  void wholeMatchesWithRandomButtons() {
    Random random = new Random(6721);
    long[] megabytes = new long[MATCHES + 1];
    for (int match = 0; match <= MATCHES; match++) {
      megabytes[match] = usedMegabytes();
      if (match == MATCHES) {
        break;
      }
      boolean blue = match % 2 == 0;
      DriverStationSim.setAllianceStationId(
          blue ? AllianceStationID.BLUE_1 : AllianceStationID.RED_1);
      setMode(false, RobotMode.AUTONOMOUS);
      run(2.0);
      selectAuto("Shoot Collect Shoot");
      run(20.0);
      setMode(false, RobotMode.TELEOPERATED);
      run(1.0);
      setMode(true, RobotMode.TELEOPERATED);
      for (int i = 0; i < 280; i++) { // 140 seconds, changing buttons every half second
        gamepad.setLeftX(random.nextDouble(-1.0, 1.0));
        gamepad.setLeftY(random.nextDouble(-1.0, 1.0));
        gamepad.setRightX(random.nextDouble(-1.0, 1.0));
        gamepad.setRightTriggerAxis(random.nextInt(4) == 0 ? 1.0 : 0.0);
        gamepad.setLeftTriggerAxis(random.nextInt(8) == 0 ? 1.0 : 0.0);
        gamepad.setRightBumperButton(random.nextInt(4) == 0);
        gamepad.setFaceDownButton(random.nextInt(8) == 0);
        gamepad.setFaceRightButton(random.nextInt(8) == 0);
        gamepad.setFaceLeftButton(random.nextInt(6) == 0);
        gamepad.setDpadDownButton(random.nextInt(20) == 0);
        gamepad.setDpadLeftButton(random.nextInt(20) == 0);
        gamepad.notifyNewData();
        run(0.5);
        double slide = getNumber("IntakeSlide/ExtensionMeters");
        assertTrue(slide > -0.03 && slide < 0.31, "The slide went to " + slide);
        assertFalse(Double.isNaN(getPose().getX()));
        assertEquals("", getErrors(), "A healthy robot should show no errors");
      }
      setMode(false, RobotMode.TELEOPERATED);
      run(1.0);
    }
    System.out.println("Loops: " + loops + ", over 20 ms: " + slowLoops);
    System.out.println("Slowest loop after the first match: " + slowestLoopMs + " ms");
    System.out.println("Memory in MB before each match: " + Arrays.toString(megabytes));
  }

  private static void run(double seconds) {
    for (double time = 0.0; time < seconds; time += Constants.loopPeriodSecs) {
      long start = System.nanoTime();
      runFor(Constants.loopPeriodSecs);
      double milliseconds = (System.nanoTime() - start) / 1e6;
      loops++;
      slowLoops += milliseconds > 20.0 ? 1 : 0;
      if (loops > 8000) { // Java is slow at first, until it has learned the code
        slowestLoopMs = Math.max(slowestLoopMs, milliseconds);
      }
      hardware.update(Constants.loopPeriodSecs);
    }
  }

  private static long usedMegabytes() {
    System.gc();
    Runtime runtime = Runtime.getRuntime();
    return (runtime.totalMemory() - runtime.freeMemory()) / 1_000_000;
  }
}
