package first.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.revrobotics.PersistMode;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.FeedbackSensor;
import com.revrobotics.spark.SparkBase;
import com.revrobotics.spark.SparkFlex;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
import com.revrobotics.spark.config.SparkMaxConfig;
import first.robot.subsystems.drive.DriveConstants.Corner;
import first.robot.subsystems.drive.DriveConstants.Corners;
import first.robot.subsystems.drive.ModuleIOSpark;
import first.robot.subsystems.feeder.FeederIOSpark;
import first.robot.subsystems.flywheel.FlywheelIOSpark;
import first.robot.subsystems.hopper.HopperIOSpark;
import first.robot.subsystems.intakeroller.IntakeRollerIOSpark;
import first.robot.subsystems.intakeslide.IntakeSlideIO.IntakeSlideIOInputs;
import first.robot.subsystems.intakeslide.IntakeSlideIOSpark;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.simulation.DriverStationSim;
import org.wpilib.simulation.SimHooks;

/**
 * Runs our real motor code against REV's simulated motor controllers, then reads back the settings
 * each controller saved.
 *
 * <p>The numbers here are typed in again on purpose, straight from Team 6721's code. If someone
 * changes a constant by accident, this test fails.
 */
class SparkSettingsTest {
  private static final Map<Integer, SparkBase> sparks = new HashMap<>();
  private static IntakeSlideIOSpark slide;

  @BeforeAll
  static void start() throws IllegalAccessException {
    System.setProperty("useRealGains", "true");
    HAL.initialize();
    SimHooks.pauseTiming();
    DriverStationSim.setDsAttached(true);

    slide = new IntakeSlideIOSpark();
    List<Object> hardware =
        List.of(
            new ModuleIOSpark(Corners.FRONT_LEFT),
            new ModuleIOSpark(Corners.FRONT_RIGHT),
            new ModuleIOSpark(Corners.BACK_LEFT),
            new ModuleIOSpark(Corners.BACK_RIGHT),
            slide,
            new IntakeRollerIOSpark(),
            new HopperIOSpark(),
            new FeederIOSpark(),
            new FlywheelIOSpark());
    for (Object io : hardware) {
      for (var field : io.getClass().getDeclaredFields()) {
        if (SparkBase.class.isAssignableFrom(field.getType())) {
          field.setAccessible(true);
          SparkBase spark = (SparkBase) field.get(io);
          sparks.put(spark.getDeviceId(), spark);
        }
      }
    }
  }

  /**
   * Team 6721's code saved motors 10 and 14 as followers. A follower copies another motor and
   * ignores everything else. This checks that the kind of reset our code uses turns that off.
   */
  @Test
  void resettingAMotorControllerStopsItFollowing() {
    try (SparkMax spark = new SparkMax(CanIds.MECHANISM_BUS, 50, MotorType.kBrushless)) {
      SparkMaxConfig follower = new SparkMaxConfig();
      follower.follow(49, true);
      spark.configure(follower, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);
      assertEquals(49, spark.configAccessor.getFollowerModeLeaderId());

      SparkMaxConfig ours = new SparkMaxConfig();
      ours.smartCurrentLimit(20);
      spark.configure(ours, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);
      assertEquals(0, spark.configAccessor.getFollowerModeLeaderId());
    }
  }

  @Test
  void everyMotorControllerGotItsSettings() {
    assertEquals(16, sparks.size());
    // Drive motors: front left, front right, back left, back right
    for (int id : new int[] {8, 2, 5, 4}) {
      check(id, false, 40, IdleMode.kBrake);
    }
    // Steering motors, in the same order
    for (int id : new int[] {7, 1, 6, 3}) {
      check(id, true, 20, IdleMode.kBrake);
      var steering = ((SparkMax) sparks.get(id)).configAccessor;
      assertEquals(FeedbackSensor.kAbsoluteEncoder, steering.closedLoop.getFeedbackSensor());
      assertTrue(steering.closedLoop.getPositionWrappingEnabled());
      assertEquals(0.0, steering.closedLoop.getPositionWrappingMinInput());
      assertEquals(1.0, steering.closedLoop.getPositionWrappingMaxInput());
      assertFalse(steering.absoluteEncoder.getInverted());
      assertEquals(21.99, steering.closedLoop.getP(), 0.01);
    }
    check(11, false, 40, IdleMode.kBrake); // intake slide
    check(9, true, 50, IdleMode.kCoast); // intake rollers
    check(10, false, 50, IdleMode.kCoast);
    check(12, false, 40, IdleMode.kBrake); // hopper
    check(13, false, 50, IdleMode.kBrake); // feeder
    check(14, true, 50, IdleMode.kBrake);
    check(20, false, 60, IdleMode.kCoast); // flywheel
    check(21, true, 60, IdleMode.kCoast);
    checkInstantLimit(11, 55.0);
    checkInstantLimit(9, 60.0);
    checkInstantLimit(10, 60.0);
    checkInstantLimit(12, 55.0);
    checkInstantLimit(13, 80.0);
    checkInstantLimit(14, 80.0);
    checkInstantLimit(20, 70.0);
    checkInstantLimit(21, 70.0);
  }

  /** Team 6721's numbers, typed again, so a slip in DriveConstants shows up here. */
  @Test
  void wheelsAreWhereTeam6721MeasuredThem() {
    Corner[] corners = {
      Corners.FRONT_LEFT, Corners.FRONT_RIGHT, Corners.BACK_LEFT, Corners.BACK_RIGHT
    };
    double[] offsets = {-2.726169, -1.520, -0.0965, -1.020192};
    double[] forwardInches = {10.375, 10.375, -10.375, -10.375};
    double[] leftInches = {13.0, -13.0, 13.0, -13.0};
    for (int i = 0; i < 4; i++) {
      assertEquals(offsets[i], corners[i].encoderOffset().getRadians(), 1e-6, "Offset " + i);
      assertEquals(forwardInches[i] * 0.0254, corners[i].location().getX(), 1e-6, "Wheel " + i);
      assertEquals(leftInches[i] * 0.0254, corners[i].location().getY(), 1e-6, "Wheel " + i);
    }
  }

  private static void check(int id, boolean inverted, int amps, IdleMode idleMode) {
    var settings =
        sparks.get(id) instanceof SparkFlex flex
            ? flex.configAccessor
            : ((SparkMax) sparks.get(id)).configAccessor;
    assertEquals(inverted, settings.getInverted(), "ID " + id + " direction");
    assertEquals(amps, settings.getSmartCurrentLimit(), "ID " + id + " current limit");
    assertEquals(idleMode, settings.getIdleMode(), "ID " + id + " brake or coast");
    assertEquals(12.0, settings.getVoltageCompensation(), "ID " + id + " voltage compensation");
    assertEquals(0, settings.getFollowerModeLeaderId(), "ID " + id + " should not be a follower");
  }

  private static void checkInstantLimit(int id, double amps) {
    var settings =
        sparks.get(id) instanceof SparkFlex flex
            ? flex.configAccessor
            : ((SparkMax) sparks.get(id)).configAccessor;
    assertEquals(amps, settings.getSecondaryCurrentLimit(), 0.01, "ID " + id + " instant limit");
  }

  /** The soft limits have to work even if the rest of our code has a mistake in it. */
  @Test
  void theSlideStopsAtItsSoftLimits() {
    SimTest.setMode(true, RobotMode.TELEOPERATED);
    double farthestOut = pushSlide(3.0, 4.0);
    assertEquals(0.279, farthestOut, 0.02);
    double farthestIn = pushSlide(-3.0, 4.0);
    assertEquals(0.0, farthestIn, 0.02);
    SimTest.setMode(false, RobotMode.TELEOPERATED);
  }

  /** Pushes with a steady voltage and returns where the slide ends up, in meters. */
  private static double pushSlide(double volts, double seconds) {
    IntakeSlideIOInputs inputs = new IntakeSlideIOInputs();
    for (double time = 0.0; time < seconds; time += Constants.loopPeriodSecs) {
      slide.setVoltage(volts);
      SimHooks.stepTiming(Constants.loopPeriodSecs);
      slide.updateInputs(inputs);
    }
    return inputs.extensionMeters;
  }
}
