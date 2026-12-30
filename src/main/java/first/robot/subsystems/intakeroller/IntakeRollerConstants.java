package first.robot.subsystems.intakeroller;

import first.robot.util.Tuning;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the intake roller. The sections are explained in {@link
 * first.robot.subsystems.roller.RollerConstants}. The CAN IDs are in {@link first.robot.CanIds}.
 *
 * <p>The gear ratio, current limit and motor directions are from Team 6721's 2026 robot. The gains
 * are first guesses.
 */
public final class IntakeRollerConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    public static final DCMotor MOTOR = DCMotor.getNeo(2);

    /** Motor turns for one roller turn. */
    public static final double GEAR_RATIO = 1.0;

    /** How hard the roller is to spin up. This one is a guess. */
    // TODO: Work this out from the weight and radius of your roller, like RollerConstants does.
    public static final double MOI_KG_M2 = 0.001;

    /** Fastest the roller can spin with nothing touching it. */
    public static final double MAX_RPM =
        UnitConversions.radiansPerSecondToRotationsPerMinute(MOTOR.freeSpeed) / GEAR_RATIO;
  }

  /** How the motor controllers are set up. */
  public static final class Motor {
    /** Change both if a positive voltage pushes balls out. */
    public static final boolean ONE_INVERTED = true;

    /** The motors face each other, so one has to be the opposite of the other. */
    public static final boolean TWO_INVERTED = false;

    /** For each motor. Protects it from a jam. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 50;

    /** If the current ever jumps this high, the motor controller cuts power for an instant. */
    public static final double INSTANT_CURRENT_LIMIT_AMPS = 60.0;
  }

  /** Where you want the mechanism to go. You can change these live. */
  public static final class Setpoints {
    /** Team 6721 ran full power here, about 5600 RPM. This starts slower on purpose. */
    public static final TunableDouble INTAKE_RPM = Tuning.number("IntakeRoller/IntakeRpm", 3000.0);

    /** Negative, to push balls out. */
    public static final TunableDouble SPIT_RPM = Tuning.number("IntakeRoller/SpitRpm", -2800.0);

    /** A slow speed for squeezing balls while shooting. */
    public static final TunableDouble SQUEEZE_RPM = Tuning.number("IntakeRoller/SqueezeRpm", 950.0);
  }

  /** How it gets there. You can change these live. Tune kS and kV first, then kP. */
  public static final class Gains {
    /** Volts per RPM, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_RPM;

    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.gain("IntakeRoller/kS", 0.0);

    /** Volts added for each RPM of speed you ask for. */
    public static final TunableDouble KV = Tuning.gain("IntakeRoller/kV", KV_ESTIMATE);

    /** Volts added for each RPM of error. */
    public static final TunableDouble KP = Tuning.gain("IntakeRoller/kP", 0.0005);

    /** Volts removed as the error shrinks. Rollers usually don't need this. */
    public static final TunableDouble KD = Tuning.gain("IntakeRoller/kD", 0.0);
  }

  private IntakeRollerConstants() {}
}
