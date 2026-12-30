package first.robot.subsystems.hopper;

import first.robot.util.Tuning;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the hopper. The sections are explained in {@link
 * first.robot.subsystems.roller.RollerConstants}. The CAN ID is in {@link first.robot.CanIds}.
 *
 * <p>The gear ratio, current limit and motor direction are from Team 6721's 2026 robot. The gains
 * are first guesses.
 */
public final class HopperConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    public static final DCMotor MOTOR = DCMotor.getNeo(1);

    /** Motor turns for one roller turn. */
    public static final double GEAR_RATIO = 4.0;

    /** How hard the rollers are to spin up. This one is a guess. */
    // TODO: Work this out from the weight and radius of your rollers, like RollerConstants does.
    public static final double MOI_KG_M2 = 0.001;

    /** Fastest the rollers can spin with nothing touching them. */
    public static final double MAX_RPM =
        UnitConversions.radiansPerSecondToRotationsPerMinute(MOTOR.freeSpeed) / GEAR_RATIO;
  }

  /** How the motor controller is set up. */
  public static final class Motor {
    /** Change this if a positive voltage moves balls toward the intake. */
    public static final boolean INVERTED = false;

    /** Protects the motor if a ball jams. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 40;

    /** If the current ever jumps this high, the motor controller cuts power for an instant. */
    public static final double INSTANT_CURRENT_LIMIT_AMPS = 55.0;
  }

  /** Where you want the mechanism to go. You can change these live. */
  public static final class Setpoints {
    /** Close to full speed. Team 6721 ran full power here. */
    public static final TunableDouble FEED_RPM = Tuning.number("Hopper/FeedRpm", 1200.0);

    /** Negative, to move balls toward the intake. */
    public static final TunableDouble SPIT_RPM = Tuning.number("Hopper/SpitRpm", -700.0);
  }

  /** How it gets there. You can change these live. Tune kS and kV first, then kP. */
  public static final class Gains {
    /** Volts per RPM, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_RPM;

    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.gain("Hopper/kS", 0.0);

    /** Volts added for each RPM of speed you ask for. */
    public static final TunableDouble KV = Tuning.gain("Hopper/kV", KV_ESTIMATE);

    /** Volts added for each RPM of error. */
    public static final TunableDouble KP = Tuning.gain("Hopper/kP", 0.002);

    /** Volts removed as the error shrinks. Rollers usually don't need this. */
    public static final TunableDouble KD = Tuning.gain("Hopper/kD", 0.0);
  }

  private HopperConstants() {}
}
