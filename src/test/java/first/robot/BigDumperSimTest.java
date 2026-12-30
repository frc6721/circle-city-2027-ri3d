package first.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import first.robot.Constants.RobotType;
import first.robot.commands.BigDumperCommands;
import first.robot.subsystems.flywheel.FlywheelConstants;
import first.robot.subsystems.flywheel.FlywheelConstants.ShotTable;
import first.robot.subsystems.intakeroller.IntakeRollerConstants;
import first.robot.subsystems.intakeslide.IntakeSlideConstants;
import first.robot.util.Hub;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.hal.AllianceStationID;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.util.MathUtil;
import org.wpilib.simulation.DriverStationSim;

/** Starts the big dumper in simulation, presses buttons, and checks what happens. */
class BigDumperSimTest extends SimTest {
  private static double out;
  private static final AllianceStationID[] BOTH_ALLIANCES = {
    AllianceStationID.BLUE_1, AllianceStationID.RED_1
  };

  @BeforeAll
  static void startBigDumper() {
    startRobot(RobotType.BIG_DUMPER);
    // Read this after the robot starts. Tuning numbers need the logger to be running.
    out = IntakeSlideConstants.Setpoints.OUT.get();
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
    gamepad.notifyNewData();
    setMode(false, RobotMode.TELEOPERATED);
    runFor(1.0);
  }

  @Test
  void collectingSlidesOutAndStowingSlidesIn() {
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setRightTriggerAxis(1.0);
    gamepad.notifyNewData();
    runFor(2.0);
    assertEquals(out, getNumber("IntakeSlide/ExtensionMeters"), 0.01);
    assertEquals(
        IntakeRollerConstants.Setpoints.INTAKE_RPM.get(),
        getNumber("IntakeRoller/VelocityRpm"),
        150.0);

    gamepad.setRightTriggerAxis(0.0);
    gamepad.notifyNewData();
    runFor(0.5);
    assertEquals(0.0, getNumber("IntakeRoller/AppliedVolts"), 0.01);
    assertEquals(out, getNumber("IntakeSlide/ExtensionMeters"), 0.01, "It should stay out");

    gamepad.setFaceDownButton(true);
    gamepad.notifyNewData();
    runFor(2.0);
    assertEquals(0.0, getNumber("IntakeSlide/ExtensionMeters"), 0.01);
    assertEquals(0.0, getNumber("IntakeRoller/AppliedVolts"), 0.01);
  }

  @Test
  void spittingRunsEverythingBackward() {
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setLeftTriggerAxis(1.0);
    gamepad.notifyNewData();
    runFor(1.0);
    assertTrue(getNumber("IntakeRoller/VelocityRpm") < -1000.0);
    assertTrue(getNumber("Hopper/VelocityRpm") < -300.0);
    assertTrue(getNumber("Feeder/VelocityRpm") < -300.0);
    assertEquals(0.0, getNumber("Flywheel/AppliedVolts"), 0.01);
  }

  @Test
  void fixedShotWaitsForTheFlywheel() {
    slideOut();
    gamepad.setFaceLeftButton(true);
    gamepad.notifyNewData();
    runFor(0.06);
    assertEquals(0.0, getNumber("Feeder/AppliedVolts"), 0.01, "Fed before it was ready");

    runFor(1.0);
    assertEquals(
        FlywheelConstants.Setpoints.FIXED_SHOT_RPM.get(),
        getNumber("Flywheel/VelocityRpm"),
        FlywheelConstants.Setpoints.TOLERANCE_RPM.get());
    assertTrue(getNumber("Feeder/VelocityRpm") > 1000.0);
    assertTrue(getNumber("Hopper/VelocityRpm") > 1000.0);
    assertEquals(out, getNumber("IntakeSlide/ExtensionMeters"), 0.01, "Squeezed too soon");

    runFor(1.0);
    assertEquals(-1.0, getNumber("IntakeSlide/AppliedVolts"), 0.01, "It should be squeezing");
    double extension = getNumber("IntakeSlide/ExtensionMeters");
    assertTrue(extension < out - 0.02 && extension > 0.02, "Squeezed to " + extension);

    gamepad.setFaceLeftButton(false);
    gamepad.notifyNewData();
    runFor(0.3);
    double stoppedAt = getNumber("IntakeSlide/ExtensionMeters");
    runFor(0.5);
    assertEquals(stoppedAt, getNumber("IntakeSlide/ExtensionMeters"), 0.005, "It should stay put");
    assertEverythingStopped();
  }

  @Test
  void aimAndShootWorksForBothAlliances() {
    for (var station : BOTH_ALLIANCES) {
      startNextToHub(station);
      gamepad.setLeftY(1.0); // Pull the stick back to drive away from the hub
      gamepad.setLeftX(0.6);
      gamepad.setRightX(0.5); // Turn, so the robot has to aim
      gamepad.notifyNewData();
      runFor(0.8);
      gamepad.setLeftX(0.0);
      gamepad.setLeftY(0.0);
      gamepad.setRightX(0.0);
      gamepad.notifyNewData();
      runFor(0.5);
      assertTrue(Hub.getAimErrorDegrees(getPose()) > 10.0, "The test should start off target");

      gamepad.setRightBumperButton(true);
      gamepad.notifyNewData();
      runFor(1.8); // Less than the timeout, so this only passes if it was really ready
      Pose2d robot = getPose();
      assertBackPointsAtHub(station);
      assertEquals(
          ShotTable.getRpm(Hub.getDistanceMeters(robot)),
          getNumber("Flywheel/VelocityRpm"),
          FlywheelConstants.Setpoints.TOLERANCE_RPM.get());
      assertTrue(getNumber("Feeder/VelocityRpm") > 1000.0);

      gamepad.setRightBumperButton(false);
      gamepad.notifyNewData();
      runFor(0.1);
      assertEverythingStopped();
      letGoOfEverything();
    }
  }

  @Test
  void itShootsAnywayIfItCantAim() {
    assumeTrue(Constants.TUNING_ENABLED); // Skip this test when live tuning is turned off
    double before = BigDumperCommands.AIM_TOLERANCE_DEGREES.get();
    BigDumperCommands.AIM_TOLERANCE_DEGREES.set(0.0); // Now no aim is ever good enough
    try {
      startNextToHub(AllianceStationID.BLUE_1);
      gamepad.setRightBumperButton(true);
      gamepad.notifyNewData();
      runFor(BigDumperCommands.GET_READY_TIMEOUT_SECONDS - 0.2);
      assertEquals(0.0, getNumber("Feeder/AppliedVolts"), 0.01);
      runFor(0.5);
      assertTrue(getNumber("Feeder/AppliedVolts") > 1.0);
    } finally {
      BigDumperCommands.AIM_TOLERANCE_DEGREES.set(before);
    }
  }

  @Test
  void disablingStopsAShot() {
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setFaceLeftButton(true);
    gamepad.notifyNewData();
    runFor(1.8);
    setMode(false, RobotMode.TELEOPERATED);
    runFor(0.1);
    assertEverythingStopped();
    assertEquals(0.0, getNumber("IntakeSlide/AppliedVolts"), 0.01);
  }

  @Test
  void shootAutoWorksForBothAlliances() {
    for (var station : BOTH_ALLIANCES) {
      startNextToHub(station);
      setMode(false, RobotMode.AUTONOMOUS);
      runFor(0.1);
      selectAuto("Shoot");
      runFor(4.0);
      assertEquals(2.7, Hub.getDistanceMeters(getPose()), 0.1, station.toString());
      assertBackPointsAtHub(station);
      assertTrue(getNumber("Feeder/VelocityRpm") > 1000.0, station + " should be shooting");
      runFor(5.0);
      assertEverythingStopped();
      letGoOfEverything();
    }
  }

  @Test
  void shootCollectShootAutoStaysOnOurSide() {
    for (var station : BOTH_ALLIANCES) {
      startNextToHub(station);
      setMode(false, RobotMode.AUTONOMOUS);
      runFor(0.1);
      selectAuto("Shoot Collect Shoot");
      double farthestOut = 0.0;
      for (int i = 0; i < 15; i++) {
        runFor(1.0);
        farthestOut = Math.max(farthestOut, getNumber("IntakeSlide/ExtensionMeters"));
        Pose2d robot = getPose();
        assertTrue(Math.abs(robot.getX()) > 4.0, station + " crossed the hub: " + robot);
        assertTrue(Math.abs(robot.getX()) < 7.0, station + " hit the wall or tower: " + robot);
      }
      assertEquals(out, farthestOut, 0.02, "It should have collected");
      assertEquals(2.7, Hub.getDistanceMeters(getPose()), 0.1, station.toString());
      assertEverythingStopped();
      letGoOfEverything();
    }
  }

  private void slideOut() {
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setFaceRightButton(true);
    gamepad.notifyNewData();
    runFor(2.0);
    gamepad.setFaceRightButton(false);
    gamepad.notifyNewData();
    runFor(0.1);
  }

  private void startNextToHub(AllianceStationID station) {
    DriverStationSim.setAllianceStationId(station);
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setDpadDownButton(true);
    gamepad.notifyNewData();
    runFor(0.1);
    gamepad.setDpadDownButton(false);
    gamepad.notifyNewData();
    runFor(0.1);
    double side = station == AllianceStationID.BLUE_1 ? 1.0 : -1.0;
    assertEquals(4.72 * side, getPose().getX(), 0.01, "Blue is on the +X side");
  }

  /** Works out the direction without using Hub, so a mistake in Hub can't hide itself. */
  private static void assertBackPointsAtHub(AllianceStationID station) {
    Pose2d robot = getPose();
    double hubX = station == AllianceStationID.BLUE_1 ? 3.65 : -3.65;
    double directionToHub = Math.atan2(-robot.getY(), hubX - robot.getX());
    double back = robot.getRotation().getRadians() + Math.PI;
    double error = Math.toDegrees(MathUtil.inputModulus(back - directionToHub, -Math.PI, Math.PI));
    assertEquals(0.0, error, 2.0, station + " should have its back toward the hub");
  }

  private static void assertEverythingStopped() {
    for (String name : new String[] {"IntakeRoller", "Hopper", "Feeder", "Flywheel"}) {
      assertEquals(0.0, getNumber(name + "/AppliedVolts"), 0.01, name + " is still running");
    }
  }
}
