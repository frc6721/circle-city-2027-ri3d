package first.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.drive.DriveConstants.Corner;
import first.robot.subsystems.drive.DriveConstants.Corners;
import first.robot.subsystems.drive.GyroIO;
import first.robot.subsystems.drive.ModuleIOSim;
import first.robot.subsystems.feeder.Feeder;
import first.robot.subsystems.feeder.FeederIO;
import first.robot.subsystems.flywheel.Flywheel;
import first.robot.subsystems.flywheel.FlywheelIO;
import first.robot.subsystems.hopper.Hopper;
import first.robot.subsystems.hopper.HopperIO;
import first.robot.subsystems.intakeroller.IntakeRoller;
import first.robot.subsystems.intakeroller.IntakeRollerIO;
import first.robot.subsystems.intakeslide.IntakeSlide;
import first.robot.subsystems.intakeslide.IntakeSlideConstants.Physical;
import first.robot.subsystems.intakeslide.IntakeSlideIO;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.wpilib.command2.CommandScheduler;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.kinematics.ChassisVelocities;
import org.wpilib.simulation.DriverStationSim;
import org.wpilib.simulation.SimHooks;

/** Breaks one thing at a time and checks that the robot stays calm. */
class BrokenHardwareTest {
  private static boolean oneSparkIsSilent;

  @BeforeAll
  static void start() {
    System.setProperty("useRealGains", "true");
    HAL.initialize();
    SimHooks.pauseTiming();
    DriverStationSim.setDsAttached(true);
  }

  @BeforeEach
  void enable() {
    oneSparkIsSilent = false;
    SimTest.setMode(true, RobotMode.TELEOPERATED);
  }

  @AfterEach
  void removeEverything() {
    CommandScheduler.getInstance().cancelAll();
    CommandScheduler.getInstance().unregisterAllSubsystems();
  }

  private static void run(double seconds) {
    for (double time = 0.0; time < seconds; time += Constants.loopPeriodSecs) {
      SimHooks.stepTiming(Constants.loopPeriodSecs);
      CommandScheduler.getInstance().run();
    }
  }

  // Swerve

  /** A simulated module whose drive motor controller can lose power. */
  private static class BreakableModule extends ModuleIOSim {
    private double positionWhenPowerWasLost = 0.0;
    private double lastPosition = 0.0;

    BreakableModule(Corner corner) {
      super(corner);
    }

    void losePower() {
      positionWhenPowerWasLost = lastPosition;
    }

    @Override
    public void updateInputs(ModuleIOInputs inputs) {
      super.updateInputs(inputs);
      lastPosition = inputs.drivePositionRad;
      inputs.drivePositionRad -= positionWhenPowerWasLost;
      inputs.odometryDrivePositionsRad = new double[] {inputs.drivePositionRad};
      if (oneSparkIsSilent) {
        // SparkOdometryThread throws out a sample if any motor controller did not answer
        inputs.driveConnected = false;
        inputs.odometryTimestamps = new double[] {};
        inputs.odometryDrivePositionsRad = new double[] {};
        inputs.odometryTurnPositions = new Rotation2d[] {};
      }
    }
  }

  private static class FakeGyro implements GyroIO {
    boolean connected = true;

    @Override
    public void updateInputs(GyroIOInputs inputs) {
      inputs.connected = connected;
      inputs.odometryYawPositions =
          connected && !oneSparkIsSilent ? new Rotation2d[] {Rotation2d.ZERO} : new Rotation2d[] {};
    }
  }

  private final BreakableModule frontLeft = new BreakableModule(Corners.FRONT_LEFT);
  private final FakeGyro gyro = new FakeGyro();

  private Drive makeDrivingRobot() {
    Drive drive =
        new Drive(
            gyro,
            frontLeft,
            new BreakableModule(Corners.FRONT_RIGHT),
            new BreakableModule(Corners.BACK_LEFT),
            new BreakableModule(Corners.BACK_RIGHT));
    drive.setDefaultCommand(drive.run(() -> drive.runVelocity(new ChassisVelocities(1, 0, 0))));
    run(5.0);
    assertEquals(5.0, drive.getPose().getX(), 0.3);
    return drive;
  }

  @Test
  void aDriveMotorLosingPowerDoesNotMakeTheRobotLost() {
    Drive drive = makeDrivingRobot();
    double before = drive.getPose().getX();
    frontLeft.losePower();
    run(0.1);
    assertEquals(before + 0.1, drive.getPose().getX(), 0.1);
    run(1.0);
    assertEquals(before + 1.1, drive.getPose().getX(), 0.15);
    assertEquals(0.0, drive.getPose().getY(), 0.05);
  }

  @Test
  void theRobotKeepsTrackAfterAShortDropout() {
    Drive drive = makeDrivingRobot();
    double before = drive.getPose().getX();
    oneSparkIsSilent = true;
    run(1.0);
    oneSparkIsSilent = false;
    run(0.1);
    assertEquals(before + 1.1, drive.getPose().getX(), 0.15);
  }

  /** A motor controller takes a moment to start again, and sends nothing until then. */
  @Test
  void aSlowRestartDoesNotMakeTheRobotLostEither() {
    Drive drive = makeDrivingRobot();
    double before = drive.getPose().getX();
    oneSparkIsSilent = true;
    run(0.5);
    frontLeft.losePower();
    oneSparkIsSilent = false;
    run(0.5);
    // We lose the half second when we could not see the wheel, but no more than that
    assertEquals(before + 1.0, drive.getPose().getX(), 0.3);
  }

  @Test
  void aGyroThatIsUnpluggedIsReplacedByTheWheels() {
    Drive drive = makeDrivingRobot();
    gyro.connected = false;
    CommandScheduler.getInstance()
        .schedule(drive.run(() -> drive.runVelocity(new ChassisVelocities(0, 0, 1))));
    run(1.0);
    assertEquals(1.0, drive.getRotation().getRadians(), 0.25);
  }

  // Intake slide

  /** A slide that is not where the robot code thinks it is. */
  private static class FakeSlide implements IntakeSlideIO {
    boolean connected = true;
    boolean positionKnown = true;
    double volts = 0.0;
    double biggestVolts = 0.0;
    double realPosition = 0.0;
    double positionError = 0.0;

    @Override
    public void updateInputs(IntakeSlideIOInputs inputs) {
      double speed = volts / 12.0 * Physical.MAX_SPEED_METERS_PER_SEC;
      realPosition =
          Math.clamp(
              realPosition + speed * Constants.loopPeriodSecs,
              Physical.MIN_EXTENSION_METERS,
              Physical.MAX_EXTENSION_METERS);
      inputs.connected = connected;
      inputs.positionKnown = positionKnown;
      inputs.extensionMeters = realPosition - positionError;
    }

    @Override
    public void setVoltage(double volts) {
      this.volts = volts;
      biggestVolts = Math.max(biggestVolts, Math.abs(volts));
    }
  }

  @Test
  void theSlideStopsWhenItLosesItsPositionOrItsWire() {
    for (boolean wire : new boolean[] {true, false}) {
      FakeSlide io = new FakeSlide();
      IntakeSlide slide = new IntakeSlide(io);
      CommandScheduler.getInstance().schedule(slide.goToExtension(() -> 0.28));
      run(0.5);
      assertTrue(io.volts > 0.1, "It should be moving first");
      io.connected = !wire;
      io.positionKnown = wire;
      run(0.1);
      assertEquals(0.0, io.volts);
    }
  }

  /** If the intake starts partly out, our numbers are wrong and it hits the end of its track. */
  @Test
  void startingPartlyOutOnlyPushesGentlyOnTheEndOfTheTrack() {
    FakeSlide io = new FakeSlide();
    io.realPosition = 0.15;
    io.positionError = 0.15;
    IntakeSlide slide = new IntakeSlide(io);
    CommandScheduler.getInstance().schedule(slide.goToExtension(() -> 0.28));
    run(5.0);
    assertEquals(Physical.MAX_EXTENSION_METERS, io.realPosition, 0.001);
    assertTrue(io.biggestVolts < 3.5, "It pushed with " + io.biggestVolts + " volts");
  }

  // Rollers and flywheel

  @Test
  void rollersWithDeadSensorsStillStopWhenDisabled() {
    List<Double> volts = new ArrayList<>();
    FlywheelIO flywheelIO = fakeFlywheel(volts);
    Flywheel flywheel = new Flywheel(flywheelIO);
    IntakeRoller roller =
        new IntakeRoller(
            new IntakeRollerIO() {
              @Override
              public void updateInputs(IntakeRollerIOInputs inputs) {}

              @Override
              public void setVoltage(double value) {
                volts.add(value);
              }
            });
    Hopper hopper =
        new Hopper(
            new HopperIO() {
              @Override
              public void updateInputs(HopperIOInputs inputs) {}

              @Override
              public void setVoltage(double value) {
                volts.add(value);
              }
            });
    Feeder feeder =
        new Feeder(
            new FeederIO() {
              @Override
              public void updateInputs(FeederIOInputs inputs) {}

              @Override
              public void setVoltage(double value) {
                volts.add(value);
              }
            });
    CommandScheduler.getInstance()
        .schedule(flywheel.runAtSpeed(() -> 3500.0), roller.intake(), hopper.feed(), feeder.feed());
    run(1.0);
    assertTrue(volts.size() > 100);
    // With no speed reading, PID asks for extra. The motor controller stops at 12 volts anyway.
    for (double value : volts) {
      assertTrue(Math.abs(value) < 14.0, "Asked for " + value + " volts");
    }
    // The flywheel never got to speed, so nothing should think it did
    assertTrue(!flywheel.atSpeed());

    SimTest.setMode(false, RobotMode.TELEOPERATED);
    volts.clear();
    run(0.1);
    for (double value : volts) {
      assertEquals(0.0, value);
    }
  }

  private static FlywheelIO fakeFlywheel(List<Double> volts) {
    return new FlywheelIO() {
      @Override
      public void updateInputs(FlywheelIOInputs inputs) {}

      @Override
      public void setVoltage(double value) {
        volts.add(value);
      }
    };
  }
}
