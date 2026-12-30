package first.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import first.robot.Constants.RobotType;
import first.robot.subsystems.drive.DriveConstants.Limits;
import first.robot.subsystems.elevator.ElevatorConstants;
import first.robot.subsystems.roller.RollerConstants.Setpoints;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.hal.AllianceStationID;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.networktables.NetworkTableInstance;
import org.wpilib.simulation.DriverStationSim;
import org.wpilib.tunable.TunableDouble;

/**
 * Starts the whole starter robot in simulation, presses buttons, and checks what happens.
 *
 * <p>This runs every time you build, on your laptop and on GitHub. If it fails, your last change
 * broke something, even if the code still compiles.
 */
class RobotSimTest extends SimTest {
  @BeforeAll
  static void startStarterRobot() {
    startRobot(RobotType.STARTER);
  }

  @BeforeEach
  void letGoOfEverything() {
    gamepad.setLeftX(0.0);
    gamepad.setLeftY(0.0);
    gamepad.setRightX(0.0);
    gamepad.setRightBumperButton(false);
    gamepad.setLeftBumperButton(false);
    gamepad.setDpadUpButton(false);
    gamepad.setDpadRightButton(false);
    gamepad.setFaceUpButton(false);
    gamepad.setFaceRightButton(false);
    gamepad.notifyNewData();
    setMode(false, RobotMode.TELEOPERATED);
    runFor(1.0);
  }

  @Test
  void joystickDrivesTheRobot() {
    setMode(true, RobotMode.TELEOPERATED);
    Pose2d start = getPose();
    gamepad.setLeftY(-1.0); // Pushing a stick forward is negative
    gamepad.notifyNewData();
    runFor(1.0);
    double distance = getPose().getTranslation().getDistance(start.getTranslation());
    double limit = Limits.MAX_SPEED_METERS_PER_SEC;
    assertTrue(distance > 0.25 * limit, "Only drove " + distance + " meters in one second");
    assertTrue(distance <= limit, "Drove too fast: " + distance + " meters in one second");
  }

  @Test
  void driveForwardAutoMovesThenStops() {
    selectAuto("Drive Forward");
    Pose2d start = getPose();
    runFor(3.0);
    double distance = getPose().getTranslation().getDistance(start.getTranslation());
    assertEquals(2.0, distance, 0.2, "1 meter per second for 2 seconds");
  }

  @Test
  void scoreAndReturnAutoGoesThereAndBack() {
    selectAuto("Score And Return");
    // It should have arrived and be running the roller
    runFor(Constants.SLOW_FOR_FIRST_TESTS ? 2.8 : 2.2);
    Pose2d scoring = getPose();
    assertEquals(1.5, scoring.getX(), 0.1);
    assertEquals(0.5, scoring.getY(), 0.1);
    assertEquals(45.0, scoring.getRotation().getDegrees(), 5.0);
    assertTrue(getNumber("Roller/VelocityRpm") < -100.0);

    runFor(1.0); // Now it should be driving back with the roller off
    assertEquals(0.0, getNumber("Roller/AppliedVolts"), 0.01);

    runFor(3.0); // Now it should be back
    assertEquals(0.0, getPose().getTranslation().getNorm(), 0.1);
  }

  @Test
  void rollerReachesItsSpeedAndStops() {
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setRightBumperButton(true);
    gamepad.notifyNewData();
    runFor(2.0);
    assertEquals(Setpoints.INTAKE_RPM.get(), getNumber("Roller/VelocityRpm"), 50.0);

    gamepad.setRightBumperButton(false);
    gamepad.notifyNewData();
    runFor(0.1);
    assertEquals(0.0, getNumber("Roller/AppliedVolts"), 0.01);
  }

  @Test
  void disablingStopsTheRoller() {
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setRightBumperButton(true);
    gamepad.notifyNewData();
    runFor(1.0);
    assertTrue(getNumber("Roller/AppliedVolts") > 1.0);

    setMode(false, RobotMode.TELEOPERATED);
    runFor(0.1);
    assertEquals(0.0, getNumber("Roller/AppliedVolts"), 0.01);
  }

  @Test
  void elevatorArmAndSlideReachTheirGoals() {
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setDpadUpButton(true);
    gamepad.setDpadRightButton(true);
    gamepad.setFaceUpButton(true);
    gamepad.notifyNewData();
    runFor(3.0);
    assertEquals(0.8, getNumber("Elevator/HeightMeters"), 0.02);
    assertEquals(0.28, getNumber("Slide/ExtensionMeters"), 0.01);
    assertEquals(0.0, getNumber("Arm/AngleDegrees"), 2.0);
  }

  /** Does what AdvantageScope does in tuning mode: changes a number over the network. */
  @Test
  void rollerSpeedCanBeTunedLive() {
    assumeTrue(Constants.TUNING_ENABLED); // Skip this test when live tuning is turned off
    double before = Setpoints.INTAKE_RPM.get();
    tuneFromLaptop("Roller/IntakeRpm", 1300.0, () -> Setpoints.INTAKE_RPM.get() == 1300.0);

    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setRightBumperButton(true);
    gamepad.notifyNewData();
    runFor(2.0);
    assertEquals(1300.0, getNumber("Roller/VelocityRpm"), 50.0);
    tuneFromLaptop("Roller/IntakeRpm", before, () -> Setpoints.INTAKE_RPM.get() == before);
  }

  @Test
  void resettingForwardWorksForBothAlliances() {
    for (var station :
        new AllianceStationID[] {AllianceStationID.BLUE_1, AllianceStationID.RED_1}) {
      DriverStationSim.setAllianceStationId(station);
      gamepad.setFaceRightButton(true);
      gamepad.notifyNewData();
      runFor(0.1);
      Pose2d start = getPose();
      setMode(true, RobotMode.TELEOPERATED);
      gamepad.setLeftY(-1.0);
      gamepad.notifyNewData();
      runFor(1.0);

      // After a reset, forward on the stick must be forward for the robot, not backward
      assertTrue(getPose().relativeTo(start).getX() > 0.5, station + " drove the wrong way");
      letGoOfEverything();
    }
  }

  @Test
  void badTuningNumbersAreHarmless() {
    assumeTrue(Constants.TUNING_ENABLED); // Skip this test when live tuning is turned off
    TunableDouble kP = ElevatorConstants.Gains.KP;
    TunableDouble maxVelocity = ElevatorConstants.Gains.MAX_VELOCITY;
    double goodKp = kP.get();
    double goodVelocity = maxVelocity.get();

    kP.set(Double.NaN);
    assertEquals(goodKp, kP.get()); // "Not a number" should be ignored

    tuneFromLaptop("Elevator/kP", -5.0, () -> kP.get() == 0.0);
    tuneFromLaptop("Elevator/MaxVelocityMetersPerSec", 0.0, () -> maxVelocity.get() == 0.0);
    runFor(0.5); // This would crash the robot if the zero got through

    tuneFromLaptop("Elevator/kP", goodKp, () -> kP.get() == goodKp);
    tuneFromLaptop(
        "Elevator/MaxVelocityMetersPerSec", goodVelocity, () -> maxVelocity.get() == goodVelocity);
  }

  @Test
  void numbersAreLockedWhenTuningIsOff() {
    assumeFalse(Constants.TUNING_ENABLED);
    double before = Setpoints.INTAKE_RPM.get();
    NetworkTableInstance laptop = NetworkTableInstance.create();
    laptop.startClient("laptop");
    laptop.setServer("127.0.0.1", 15810);
    try {
      var number = laptop.getDoubleTopic("/Tunables/Roller/IntakeRpm").getEntry(Double.NaN);
      waitFor(() -> !Double.isNaN(number.get()));
      number.set(1300.0);
      for (int i = 0; i < 20; i++) {
        runFor(Constants.loopPeriodSecs);
        sleep(10);
      }
      assertEquals(before, Setpoints.INTAKE_RPM.get());
    } finally {
      laptop.close();
    }
  }
}
