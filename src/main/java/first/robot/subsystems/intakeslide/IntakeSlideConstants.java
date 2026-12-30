package first.robot.subsystems.intakeslide;

import first.robot.Constants;
import first.robot.util.Tuning;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the intake slide. The sections are explained in {@link
 * first.robot.subsystems.roller.RollerConstants}. The CAN ID is in {@link first.robot.CanIds}.
 *
 * <p>Everything in {@link Physical} and {@link Motor} is from Team 6721's 2026 robot. The gains are
 * first guesses.
 */
public final class IntakeSlideConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    // TODO: Update these to match your intake.
    public static final DCMotor MOTOR = DCMotor.getNeo(1);

    /** Motor turns for one pinion turn. More than 1 means the pinion is slower than the motor. */
    public static final double GEAR_RATIO = 4.0;

    /** Weight of everything that slides. */
    public static final double CARRIAGE_MASS_KG = 5.0;

    /** Radius of the gear, sprocket or spool that moves the intake. */
    public static final double PINION_RADIUS_METERS = UnitConversions.inchesToMeters(0.75);

    /** All the way in. The intake must be here when the robot turns on. */
    public static final double MIN_EXTENSION_METERS = 0.0;

    public static final double MAX_EXTENSION_METERS = UnitConversions.inchesToMeters(11.0);

    /** The intake points down a little as it slides out. Only the 3D model uses this. */
    public static final double SLOPE_DEGREES = 5.0;

    /** How far the carriage moves for one motor turn. */
    public static final double METERS_PER_MOTOR_TURN =
        2.0 * Math.PI * PINION_RADIUS_METERS / GEAR_RATIO;

    /** Fastest the carriage can move with no weight on it. */
    public static final double MAX_SPEED_METERS_PER_SEC =
        MOTOR.freeSpeed / GEAR_RATIO * PINION_RADIUS_METERS;
  }

  /** How the motor controller is set up. */
  public static final class Motor {
    /** Change this if a positive voltage moves the intake in. */
    public static final boolean INVERTED = false;

    /** Protects the motor if the intake jams. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 40;

    /** If the current ever jumps this high, the motor controller cuts power for an instant. */
    public static final double INSTANT_CURRENT_LIMIT_AMPS = 55.0;
  }

  /** Where you want the mechanism to go, in meters. You can change these live. */
  public static final class Setpoints {
    public static final TunableDouble IN = Tuning.number("IntakeSlide/InMeters", 0.0);
    public static final TunableDouble OUT = Tuning.number("IntakeSlide/OutMeters", 0.28);

    /** How hard to push in while shooting. Gentle, so balls don't get crushed. */
    public static final TunableDouble SQUEEZE_VOLTS = Tuning.gain("IntakeSlide/SqueezeVolts", 1.0);

    /** How close counts as "at the goal". */
    public static final TunableDouble TOLERANCE =
        Tuning.number("IntakeSlide/ToleranceMeters", 0.01);
  }

  /** How it gets there. You can change these live. Tune kS and kV first, then kP. */
  public static final class Gains {
    /** Volts for each meter per second, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_SPEED_METERS_PER_SEC;

    // Where there are two numbers, the first is for the real robot and the second is for
    // simulation.
    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.gain("IntakeSlide/kS", 0.0);

    /** Volts added for each meter per second of speed. */
    public static final TunableDouble KV = Tuning.gain("IntakeSlide/kV", KV_ESTIMATE);

    /** Volts added for each meter of error. */
    public static final TunableDouble KP = Tuning.gain("IntakeSlide/kP", 20.0, 40.0);

    /** Volts removed as the error shrinks. Raise it if the intake overshoots. */
    public static final TunableDouble KD = Tuning.gain("IntakeSlide/kD", 0.0);

    /** Fastest it is allowed to move. The faster number is half of what Team 6721 used. */
    public static final TunableDouble MAX_VELOCITY =
        Tuning.gain(
            "IntakeSlide/MaxVelocityMetersPerSec", Constants.SLOW_FOR_FIRST_TESTS ? 0.15 : 0.5);

    /** How quickly it is allowed to speed up and slow down. */
    public static final TunableDouble MAX_ACCELERATION =
        Tuning.gain(
            "IntakeSlide/MaxAccelerationMetersPerSec2", Constants.SLOW_FOR_FIRST_TESTS ? 0.5 : 1.0);
  }

  private IntakeSlideConstants() {}
}
