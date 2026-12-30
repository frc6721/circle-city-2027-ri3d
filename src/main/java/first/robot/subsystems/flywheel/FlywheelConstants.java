package first.robot.subsystems.flywheel;

import first.robot.util.Tuning;
import org.wpilib.math.interpolation.InterpolatingDoubleTreeMap;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the flywheel. The sections are explained in {@link
 * first.robot.subsystems.roller.RollerConstants}. The CAN IDs are in {@link first.robot.CanIds}.
 *
 * <p>These numbers are from Team 6721's 2026 robot. The simulation gains and kP are first guesses.
 */
public final class FlywheelConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    public static final DCMotor MOTOR = DCMotor.getNeoVortex(2);

    /** Motor turns for one flywheel turn. */
    public static final double GEAR_RATIO = 1.0;

    public static final double RADIUS_METERS = UnitConversions.inchesToMeters(2.0);

    /** How hard the wheels are to spin up. */
    public static final double MOI_KG_M2 = 0.0004;

    // Where and how balls leave the robot. These only change the ball path drawn in AdvantageScope.
    public static final double LAUNCH_ANGLE_DEGREES = 70.0;
    public static final double LAUNCH_HEIGHT_METERS = UnitConversions.inchesToMeters(18.0);

    /** How far the shooter is in front of the robot's center. Negative means behind it. */
    public static final double LAUNCH_X_METERS = UnitConversions.inchesToMeters(-8.0);

    /**
     * How fast balls leave, compared to the edge of the wheel. We picked this so the drawn path
     * lands in the hub at the distances in {@link ShotTable}.
     */
    public static final double BALL_SPEED_FRACTION = 0.39;

    /** Fastest the wheels can spin with nothing touching them. */
    public static final double MAX_RPM =
        UnitConversions.radiansPerSecondToRotationsPerMinute(MOTOR.freeSpeed) / GEAR_RATIO;
  }

  /** How the motor controllers are set up. */
  public static final class Motor {
    /** Change both if a positive voltage pulls balls back in. */
    public static final boolean LEFT_INVERTED = false;

    /** The motors face each other, so one has to be the opposite of the other. */
    public static final boolean RIGHT_INVERTED = true;

    /** For each motor. Protects it from a jam. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 60;

    /** If the current ever jumps this high, the motor controller cuts power for an instant. */
    public static final double INSTANT_CURRENT_LIMIT_AMPS = 70.0;
  }

  /** Where you want the mechanism to go. You can change these live. */
  public static final class Setpoints {
    /** For shooting from one spot, without aiming. */
    public static final TunableDouble FIXED_SHOT_RPM =
        Tuning.number("Flywheel/FixedShotRpm", 3500.0);

    /** Added to every shot. Raise it if every shot falls short. */
    public static final TunableDouble TRIM_RPM = Tuning.number("Flywheel/TrimRpm", 0.0);

    /** How close counts as "at speed". */
    public static final TunableDouble TOLERANCE_RPM = Tuning.number("Flywheel/ToleranceRpm", 150.0);
  }

  /** How it gets there. You can change these live. Tune kS and kV first, then kP. */
  public static final class Gains {
    /** Volts per RPM, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_RPM;

    // Where there are two numbers, the first is for the real robot and the second is for
    // simulation.

    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.gain("Flywheel/kS", 0.28, 0.0);

    /** Volts added for each RPM of speed you ask for. */
    public static final TunableDouble KV = Tuning.gain("Flywheel/kV", 0.0019, KV_ESTIMATE);

    /** Volts added for each RPM of error. */
    public static final TunableDouble KP = Tuning.gain("Flywheel/kP", 0.0006, 0.0005);

    /** Volts removed as the error shrinks. Rollers usually don't need this. */
    public static final TunableDouble KD = Tuning.gain("Flywheel/kD", 0.0);
  }

  /**
   * How fast to spin for each distance to the hub. Between two rows, the code picks a speed in
   * between.
   *
   * <p>To make your own table, park at a known distance, change the trim until shots score, and add
   * a row.
   */
  public static final class ShotTable {
    private static final InterpolatingDoubleTreeMap RPM_BY_METERS =
        new InterpolatingDoubleTreeMap();

    static {
      // From Team 6721's ShooterConstants.java (branch "iri", commit e82508c).
      // TODO: Replace these with shots measured on your robot.
      addRow(90.0, 3200.0);
      addRow(95.0, 3250.0);
      addRow(112.0, 3400.0);
      addRow(140.0, 3850.0);
      addRow(155.0, 4030.0);
      addRow(171.0, 4250.0);
      // They also have 220 and 350 inches, for passing balls across the field. We left those out,
      // so a robot that is lost can't spin the flywheel that fast.
    }

    private static void addRow(double distanceInches, double rpm) {
      RPM_BY_METERS.put(UnitConversions.inchesToMeters(distanceInches), rpm);
    }

    /** Distances outside the table use the closest row. */
    public static double getRpm(double distanceMeters) {
      return RPM_BY_METERS.get(distanceMeters);
    }

    private ShotTable() {}
  }

  private FlywheelConstants() {}
}
