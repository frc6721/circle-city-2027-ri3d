package first.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import first.robot.Constants.Mode;
import first.robot.Constants.RobotType;
import first.robot.subsystems.drive.DriveConstants.Limits;
import first.robot.util.Hub;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.hal.AllianceStationID;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.simulation.DriverStationSim;

/**
 * Runs the big dumper's real motor and gyro code, with the real gains, against pretend hardware.
 * The other big dumper test uses simpler code that never talks to a motor controller.
 */
class RealCodeSimTest extends SimTest {
  private static SimulatedHardware hardware;

  @BeforeAll
  static void start() {
    System.setProperty("useRealGains", "true");
    startRobot(RobotType.BIG_DUMPER, Mode.REAL);
    hardware = new SimulatedHardware();
  }

  @BeforeEach
  void letGoOfEverything() {
    gamepad.setLeftX(0.0);
    gamepad.setLeftY(0.0);
    gamepad.setRightX(0.0);
    gamepad.setLeftTriggerAxis(0.0);
    gamepad.setRightTriggerAxis(0.0);
    gamepad.setRightBumperButton(false);
    gamepad.setFaceDownButton(false);
    gamepad.setFaceLeftButton(false);
    gamepad.setFaceRightButton(false);
    gamepad.setDpadDownButton(false);
    gamepad.setDpadLeftButton(false);
    gamepad.notifyNewData();
    hardware.setBatteryVolts(12.0);
    for (int i = 0; i < 4; i++) {
      hardware.connectSteeringEncoder(i, 1.0);
    }
    setMode(false, RobotMode.TELEOPERATED);
    run(1.0);
  }

  /** Moves time forward for the robot code and the pretend hardware together. */
  private static void run(double seconds) {
    for (double time = 0.0; time < seconds; time += Constants.loopPeriodSecs) {
      runFor(Constants.loopPeriodSecs);
      hardware.update(Constants.loopPeriodSecs);
    }
  }

  private static void enable() {
    setMode(true, RobotMode.TELEOPERATED);
  }

  @Test
  void everyDeviceIsConnected() {
    for (String name :
        new String[] {
          "Drive/Gyro", "IntakeSlide", "IntakeRoller", "Hopper", "Feeder", "Flywheel"
        }) {
      assertTrue(getBoolean(name + "/Connected"), name);
    }
    for (int i = 0; i < 4; i++) {
      assertTrue(getBoolean("Drive/Module" + i + "/DriveConnected"), "Drive motor " + i);
      assertTrue(getBoolean("Drive/Module" + i + "/TurnConnected"), "Steering motor " + i);
    }
    assertEquals("", getErrors(), "There should be no errors");
  }

  @Test
  void stickForwardDrivesForwardWithStraightWheels() {
    enable();
    pressResetForward();
    Pose2d before = hardware.getTruePose();
    gamepad.setLeftY(-1.0);
    gamepad.notifyNewData();
    run(3.0);
    for (int i = 0; i < 4; i++) {
      // A wheel that points backward and spins backward also drives forward
      double tilt = Math.abs(hardware.getTrueWheelAngle(i).getSin());
      assertEquals(0.0, tilt, 0.03, "Wheel " + i + " should be straight");
    }
    Pose2d moved = hardware.getTruePose().relativeTo(before);
    assertTrue(moved.getX() > 1.5, "Should drive forward, not " + moved);
    assertTrue(moved.getX() < 3.1 * Limits.MAX_SPEED_METERS_PER_SEC, "Too fast: " + moved);
    assertEquals(0.0, moved.getY(), 0.1);
  }

  @Test
  void stickLeftDrivesLeftAndTurnStickLeftTurnsLeft() {
    enable();
    pressResetForward();
    Pose2d before = hardware.getTruePose();
    gamepad.setLeftX(-1.0);
    gamepad.notifyNewData();
    run(2.0);
    Pose2d moved = hardware.getTruePose().relativeTo(before);
    assertTrue(moved.getY() > 1.0, "Should drive left, not " + moved);

    gamepad.setLeftX(0.0);
    gamepad.notifyNewData();
    run(0.5);
    Rotation2d angleBefore = hardware.getTruePose().getRotation();
    gamepad.setRightX(-1.0);
    gamepad.notifyNewData();
    run(1.0);
    double turned = hardware.getTruePose().getRotation().minus(angleBefore).getDegrees();
    assertTrue(turned > 30.0, "Should turn left (counterclockwise), not " + turned);
  }

  @Test
  void theRobotKnowsWhereItIsAfterDrivingAround() {
    enable();
    pressResetForward();
    Pose2d trueStart = hardware.getTruePose();
    Pose2d codeStart = getPose();
    double[][] sticks = {{-1.0, 0.0, 0.0}, {0.0, 1.0, 0.5}, {0.7, -0.7, -1.0}, {0.0, 0.0, 0.0}};
    for (double[] stick : sticks) {
      gamepad.setLeftY(stick[0]);
      gamepad.setLeftX(stick[1]);
      gamepad.setRightX(stick[2]);
      gamepad.notifyNewData();
      run(2.0);
    }
    Pose2d trueMove = hardware.getTruePose().relativeTo(trueStart);
    Pose2d codeMove = getPose().relativeTo(codeStart);
    assertTrue(trueMove.getTranslation().getNorm() > 0.5, "The test should really drive");
    assertEquals(
        0.0, trueMove.getTranslation().getDistance(codeMove.getTranslation()), 0.15, "meters");
    assertEquals(
        0.0, trueMove.getRotation().minus(codeMove.getRotation()).getDegrees(), 2.0, "degrees");
  }

  @Test
  void collectingThenStowing() {
    enable();
    gamepad.setRightTriggerAxis(1.0);
    gamepad.notifyNewData();
    run(3.0);
    assertEquals(0.28, getNumber("IntakeSlide/ExtensionMeters"), 0.01);
    assertTrue(motorRpm(CanIds.INTAKE_ROLLER_ONE) > 2500.0);
    assertTrue(motorRpm(CanIds.INTAKE_ROLLER_TWO) > 2500.0);
    gamepad.setRightTriggerAxis(0.0);
    gamepad.setFaceDownButton(true);
    gamepad.notifyNewData();
    run(3.0);
    assertEquals(0.0, getNumber("IntakeSlide/ExtensionMeters"), 0.01);
  }

  @Test
  void fixedShotReachesItsSpeedWithTheRealGains() {
    enable();
    gamepad.setFaceLeftButton(true);
    gamepad.notifyNewData();
    run(1.0);
    assertEquals(3500.0, getNumber("Flywheel/VelocityRpm"), 100.0);
    assertEquals(3500.0, motorRpm(CanIds.FLYWHEEL_LEFT), 100.0);
    assertEquals(3500.0, motorRpm(CanIds.FLYWHEEL_RIGHT), 100.0);
    assertTrue(motorRpm(CanIds.FEEDER_LEFT) > 4000.0);
    assertTrue(motorRpm(CanIds.FEEDER_RIGHT) > 4000.0);
    assertTrue(motorRpm(CanIds.HOPPER) > 4000.0);
  }

  @Test
  void aimAndShootTurnsTheRealRobotForBothAlliances() {
    for (var station :
        new AllianceStationID[] {AllianceStationID.BLUE_1, AllianceStationID.RED_1}) {
      letGoOfEverything();
      DriverStationSim.setAllianceStationId(station);
      enable();
      gamepad.setDpadDownButton(true);
      gamepad.notifyNewData();
      run(0.1);
      gamepad.setDpadDownButton(false);
      gamepad.setLeftY(1.0);
      gamepad.setLeftX(0.5);
      gamepad.setRightX(0.7);
      gamepad.notifyNewData();
      run(2.0);
      gamepad.setLeftY(0.0);
      gamepad.setLeftX(0.0);
      gamepad.setRightX(0.0);
      gamepad.notifyNewData();
      run(0.5);
      assertTrue(Hub.getAimErrorDegrees(getPose()) > 10.0, "The test should start off target");
      gamepad.setRightBumperButton(true);
      gamepad.notifyNewData();
      run(3.0);
      assertEquals(0.0, Hub.getAimErrorDegrees(getPose()), 2.0, station.toString());
      assertTrue(motorRpm(CanIds.FEEDER_LEFT) > 4000.0, station + " should be shooting");
    }
  }

  @Test
  void eachMotorCheckTurnsOnlyItsOwnMotors() {
    int checks = 0;
    for (var option : DriverStationSim.getOpModeOptions()) {
      if (!option.group.equals("Motor Check")) {
        continue;
      }
      checks++;
      letGoOfEverything();
      setMode(false, RobotMode.AUTONOMOUS);
      run(0.1);
      selectAuto(option.name);
      run(0.4);
      // The name starts with "Motor 8 " or "Motors 9+10 "
      var expected = Arrays.asList(option.name.split(" ")[1].split("\\+"));
      for (int id = 1; id <= 21; id++) {
        if (id >= 15 && id <= 19) {
          continue; // There are no motors with these IDs
        }
        double volts = expected.contains(Integer.toString(id)) ? 1.0 : 0.0;
        assertEquals(volts, motorVolts(id), 0.1, option.name + ", motor " + id);
      }
      run(2.0);
      assertStopped();
    }
    assertEquals(13, checks);
  }

  @Test
  void bothAutosWorkForBothAlliances() {
    for (var station :
        new AllianceStationID[] {AllianceStationID.BLUE_1, AllianceStationID.RED_1}) {
      for (String auto : new String[] {"Shoot", "Shoot Collect Shoot"}) {
        letGoOfEverything();
        DriverStationSim.setAllianceStationId(station);
        setMode(false, RobotMode.AUTONOMOUS);
        run(0.1);
        selectAuto(auto);
        run(auto.equals("Shoot") ? 12.0 : 20.0);
        String name = station + " " + auto;
        assertEquals(2.7, Hub.getDistanceMeters(getPose()), 0.1, name);
        assertEquals(0.0, Hub.getAimErrorDegrees(getPose()), 3.0, name);
        assertStopped();
      }
    }
  }

  @Test
  void disablingInTheMiddleOfAShotCutsPowerToEveryMotor() {
    enable();
    gamepad.setLeftY(-1.0);
    gamepad.setFaceLeftButton(true);
    gamepad.notifyNewData();
    run(2.0);
    assertTrue(motorVolts(CanIds.FLYWHEEL_LEFT) > 5.0);
    assertTrue(motorVolts(CanIds.FEEDER_LEFT) > 5.0);
    setMode(false, RobotMode.TELEOPERATED);
    run(0.1);
    assertStopped();

    // The buttons are still held. Enabling again should not jump back into the shot.
    run(0.5);
    enable();
    run(0.5);
    assertEquals(0.0, motorVolts(CanIds.FEEDER_LEFT), 0.01);
  }

  @Test
  void aStuckSteeringEncoderShowsAnError() {
    enable();
    gamepad.setLeftY(-1.0);
    gamepad.notifyNewData();
    run(1.0);
    assertFalse(getErrors().contains("steering encoders"), getErrors());
    hardware.connectSteeringEncoder(1, 0.0);
    gamepad.setLeftY(0.0);
    gamepad.setLeftX(-1.0);
    gamepad.notifyNewData();
    run(1.0);
    assertTrue(getErrors().contains("steering encoders disagree on module 1"), getErrors());
    assertFalse(getErrors().contains("module 0"), getErrors());
  }

  @Test
  void aWrongGyroAngleIsFixedByResettingForward() {
    DriverStationSim.setAllianceStationId(AllianceStationID.RED_1);
    enable();
    pressResetForward();
    hardware.bumpGyro(90.0);
    run(0.2);
    assertEquals(90.0, getPose().getRotation().getDegrees(), 2.0, "The gyro is believed");
    pressResetForward();
    assertEquals(0.0, getPose().getRotation().getDegrees(), 1.0);
  }

  @Test
  void aLowBatteryDoesNotCrashAnything() {
    enable();
    hardware.setBatteryVolts(7.5);
    gamepad.setLeftY(-1.0);
    gamepad.setFaceLeftButton(true);
    gamepad.notifyNewData();
    run(3.0);
    assertTrue(motorVolts(CanIds.FLYWHEEL_LEFT) <= 7.6);
    hardware.setBatteryVolts(12.0);
    run(1.5);
    assertEquals(3500.0, getNumber("Flywheel/VelocityRpm"), 100.0, "It should recover");
  }

  private static void pressResetForward() {
    gamepad.setDpadLeftButton(true);
    gamepad.notifyNewData();
    run(0.1);
    gamepad.setDpadLeftButton(false);
    gamepad.notifyNewData();
    run(0.1);
  }

  private static void assertStopped() {
    for (int id : new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 20, 21}) {
      assertEquals(0.0, motorVolts(id), 0.3, "Motor " + id + " still has power");
    }
  }

  private static double motorRpm(int id) {
    return SimulatedHardware.getMotorRpm(CanIds.MECHANISM_BUS, id);
  }

  private static double motorVolts(int id) {
    return SimulatedHardware.getMotorVolts(CanIds.MECHANISM_BUS, id);
  }

  private static boolean getBoolean(String name) {
    getNumber("Timestamp"); // Waits for the logger
    return robotTables.getEntry("/AdvantageKit/" + name).getBoolean(false);
  }

  /** The red messages a driver would see in AdvantageScope or the dashboard. */
  private static String getErrors() {
    getNumber("Timestamp"); // Waits for the logger
    String[] errors =
        robotTables
            .getEntry("/AdvantageKit/RealOutputs/Alerts/errors")
            .getStringArray(new String[] {});
    return String.join(" | ", Arrays.asList(errors));
  }
}
