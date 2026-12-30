package first.robot.subsystems.feeder;

import first.robot.util.Tuning;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the feeder. The sections are explained in {@link
 * first.robot.subsystems.roller.RollerConstants}. The CAN IDs are in {@link first.robot.CanIds}.
 *
 * <p>These numbers are from Team 6721's 2026 robot. The simulation gains and kP are first guesses.
 */
public final class FeederConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    public static final DCMotor MOTOR = DCMotor.getNeo(2);

    /** Motor turns for one roller turn. */
    public static final double GEAR_RATIO = 4.0;

    /** How hard the rollers are to spin up. */
    public static final double MOI_KG_M2 = 0.0025;

    /** Fastest the rollers can spin with nothing touching them. */
    public static final double MAX_RPM =
        UnitConversions.radiansPerSecondToRotationsPerMinute(MOTOR.freeSpeed) / GEAR_RATIO;
  }

  /** How the motor controllers are set up. */
  public static final class Motor {
    /** Change both if a positive voltage moves balls down. */
    public static final boolean LEFT_INVERTED = false;

    /** The motors face each other, so one has to be the opposite of the other. */
    public static final boolean RIGHT_INVERTED = true;

    /** For each motor. Protects it from a jam. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 50;

    /** If the current ever jumps this high, the motor controller cuts power for an instant. */
    public static final double INSTANT_CURRENT_LIMIT_AMPS = 80.0;
  }

  /** Where you want the mechanism to go. You can change these live. */
  public static final class Setpoints {
    /** Roller speed, not motor speed. This is 4700 RPM at the motor. */
    public static final TunableDouble FEED_RPM = Tuning.number("Feeder/FeedRpm", 1175.0);

    /** Negative, to move balls down. */
    public static final TunableDouble SPIT_RPM = Tuning.number("Feeder/SpitRpm", -700.0);
  }

  /** How it gets there. You can change these live. Tune kS and kV first, then kP. */
  public static final class Gains {
    /** Volts per RPM, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_RPM;

    // Where there are two numbers, the first is for the real robot and the second is for
    // simulation.

    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.gain("Feeder/kS", 0.19, 0.0);

    /** Volts added for each RPM of speed you ask for. */
    public static final TunableDouble KV = Tuning.gain("Feeder/kV", 0.0078, KV_ESTIMATE);

    /** Volts added for each RPM of error. */
    public static final TunableDouble KP = Tuning.gain("Feeder/kP", 0.0, 0.002);

    /** Volts removed as the error shrinks. Rollers usually don't need this. */
    public static final TunableDouble KD = Tuning.gain("Feeder/kD", 0.0);
  }

  private FeederConstants() {}
}
