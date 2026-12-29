package first.robot.subsystems.slide;

import first.robot.util.Tuning;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the slide. The sections are explained in {@link
 * first.robot.subsystems.roller.RollerConstants}. The CAN ID is in {@link first.robot.CanIds}.
 */
public final class SlideConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    // TODO: Update these to match your slide.
    public static final DCMotor MOTOR = DCMotor.getNeo(1);

    /** Motor turns for one pinion turn. More than 1 means the pinion is slower than the motor. */
    public static final double GEAR_RATIO = 9.0;

    /** Weight of everything the slide pushes. */
    public static final double CARRIAGE_MASS_KG = UnitConversions.lbsToKilograms(10.0);

    /** Radius of the gear, sprocket or spool that moves the slide. */
    public static final double PINION_RADIUS_METERS = UnitConversions.inchesToMeters(0.88);

    /** All the way in. The slide must be here when the robot turns on. */
    public static final double MIN_EXTENSION_METERS = 0.0;

    public static final double MAX_EXTENSION_METERS = UnitConversions.inchesToMeters(12.0);

    /** How far the carriage moves for one motor turn. */
    public static final double METERS_PER_MOTOR_TURN =
        2.0 * Math.PI * PINION_RADIUS_METERS / GEAR_RATIO;

    /** Fastest the carriage can move with no weight on it. */
    public static final double MAX_SPEED_METERS_PER_SEC =
        MOTOR.freeSpeed / GEAR_RATIO * PINION_RADIUS_METERS;
  }

  /** How the motor controller is set up. */
  public static final class Motor {
    /** Change this if a positive voltage moves the slide in. */
    public static final boolean INVERTED = false;

    /** Protects the motor if the slide jams. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 40;
  }

  /** Where you want the mechanism to go, in meters. You can change these live. */
  public static final class Setpoints {
    public static final TunableDouble IN = Tuning.number("Slide/InMeters", 0.0);
    public static final TunableDouble OUT = Tuning.number("Slide/OutMeters", 0.28);

    /** How close counts as "at the goal". */
    public static final TunableDouble TOLERANCE = Tuning.number("Slide/ToleranceMeters", 0.01);
  }

  /** How it gets there. You can change these live. Tune kS and kV first, then kP. */
  public static final class Gains {
    /** Volts for each meter per second, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_SPEED_METERS_PER_SEC;

    // Where there are two numbers, the first is for the real robot and the second is for
    // simulation.
    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.gain("Slide/kS", 0.0);

    /** Volts added for each meter per second of speed. */
    public static final TunableDouble KV = Tuning.gain("Slide/kV", KV_ESTIMATE);

    /** Volts added for each meter of error. */
    public static final TunableDouble KP = Tuning.gain("Slide/kP", 20.0, 40.0);

    /** Volts removed as the error shrinks. Raise it if the slide overshoots. */
    public static final TunableDouble KD = Tuning.gain("Slide/kD", 0.0);

    /** Fastest it is allowed to move. Start slow on a real robot. */
    public static final TunableDouble MAX_VELOCITY =
        Tuning.gain("Slide/MaxVelocityMetersPerSec", 0.5, 0.8);

    /** How quickly it is allowed to speed up and slow down. */
    public static final TunableDouble MAX_ACCELERATION =
        Tuning.gain("Slide/MaxAccelerationMetersPerSec2", 1.0, 3.0);
  }

  private SlideConstants() {}
}
