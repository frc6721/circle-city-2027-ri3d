package first.robot.subsystems.roller;

import first.robot.util.Tuning;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the roller. All mechanisms use the same four sections, in the same order:
 *
 * <ol>
 *   <li>{@link Physical}: what you built. Measure it, weigh it, or read it from CAD.
 *   <li>{@link Motor}: how the motor controller is set up.
 *   <li>{@link Setpoints}: where you want the mechanism to go.
 *   <li>{@link Gains}: how it gets there.
 * </ol>
 *
 * <p>The CAN ID is in {@link first.robot.CanIds}.
 */
public final class RollerConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    // TODO: Update these to match your roller.
    public static final DCMotor MOTOR = DCMotor.getNeo(1);

    /** Motor turns for one roller turn. More than 1 means the roller is slower than the motor. */
    public static final double GEAR_RATIO = 3.0;

    /** Weight of everything that spins. */
    public static final double MASS_KG = UnitConversions.lbsToKilograms(2.0);

    public static final double RADIUS_METERS = UnitConversions.inchesToMeters(2.0);

    /** How hard the roller is to spin up. This formula is for a solid cylinder. */
    public static final double MOI_KG_M2 = 0.5 * MASS_KG * RADIUS_METERS * RADIUS_METERS;

    /** Fastest the roller can spin with nothing touching it. */
    public static final double MAX_RPM =
        UnitConversions.radiansPerSecondToRotationsPerMinute(MOTOR.freeSpeed) / GEAR_RATIO;
  }

  /** How the motor controller is set up. */
  public static final class Motor {
    /** Change this if a positive voltage spins the roller the wrong way. */
    public static final boolean INVERTED = false;

    /** Protects the motor if the roller jams. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 40;
  }

  /** Where you want the mechanism to go. You can change these live. */
  public static final class Setpoints {
    public static final TunableDouble INTAKE_RPM = Tuning.number("Roller/IntakeRpm", 1000.0);
    public static final TunableDouble EJECT_RPM = Tuning.number("Roller/EjectRpm", -600.0);

    /** How close counts as "at speed". */
    public static final TunableDouble TOLERANCE_RPM = Tuning.number("Roller/ToleranceRpm", 50.0);
  }

  /** How it gets there. You can change these live. Tune kS and kV first, then kP. */
  public static final class Gains {
    /** Volts per RPM, estimated from the motor and gear ratio. A good first guess. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_RPM;

    //                                                          name         real         sim
    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.number("Roller/kS", 0.0, 0.0);

    /** Volts added for each RPM of speed you ask for. */
    public static final TunableDouble KV = Tuning.number("Roller/kV", KV_ESTIMATE, KV_ESTIMATE);

    /** Volts added for each RPM of error. */
    public static final TunableDouble KP = Tuning.number("Roller/kP", 0.002, 0.01);

    /** Volts removed as the error shrinks. Rollers usually don't need this. */
    public static final TunableDouble KD = Tuning.number("Roller/kD", 0.0, 0.0);
  }

  private RollerConstants() {}
}
