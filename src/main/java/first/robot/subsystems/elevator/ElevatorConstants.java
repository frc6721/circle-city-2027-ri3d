package first.robot.subsystems.elevator;

import first.robot.util.Tuning;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the elevator. The sections are explained in {@link
 * first.robot.subsystems.roller.RollerConstants}. The CAN ID is in {@link first.robot.CanIds}.
 */
public final class ElevatorConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    // TODO: Update these to match your elevator.
    public static final DCMotor MOTOR = DCMotor.getNeo(1);

    /** Motor turns for one drum turn. More than 1 means the drum is slower than the motor. */
    public static final double GEAR_RATIO = 12.0;

    /** Weight of everything the elevator lifts. */
    public static final double CARRIAGE_MASS_KG = UnitConversions.lbsToKilograms(10.0);

    /** Radius of the sprocket or spool that pulls the carriage up. */
    public static final double DRUM_RADIUS_METERS = UnitConversions.inchesToMeters(0.88);

    /** Height at the bottom. The elevator must be here when the robot turns on. */
    public static final double MIN_HEIGHT_METERS = 0.0;

    public static final double MAX_HEIGHT_METERS = UnitConversions.inchesToMeters(40.0);

    /** How far the carriage moves for one motor turn. */
    public static final double METERS_PER_MOTOR_TURN =
        2.0 * Math.PI * DRUM_RADIUS_METERS / GEAR_RATIO;

    /** Fastest the carriage can move with no weight on it. */
    public static final double MAX_SPEED_METERS_PER_SEC =
        MOTOR.freeSpeed / GEAR_RATIO * DRUM_RADIUS_METERS;
  }

  /** How the motor controller is set up. */
  public static final class Motor {
    /** Change this if a positive voltage moves the elevator down. */
    public static final boolean INVERTED = false;

    /** Protects the motor if the elevator jams. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 40;
  }

  /** Where you want the mechanism to go, in meters. You can change these live. */
  public static final class Setpoints {
    public static final TunableDouble LOW = Tuning.number("Elevator/LowMeters", 0.0);
    public static final TunableDouble HIGH = Tuning.number("Elevator/HighMeters", 0.8);

    /** How close counts as "at the goal". */
    public static final TunableDouble TOLERANCE = Tuning.number("Elevator/ToleranceMeters", 0.02);
  }

  /** How it gets there. You can change these live. Tune kG first, then kV, then kP. */
  public static final class Gains {
    /** Volts needed to hold the carriage still, estimated from its weight. */
    private static final double KG_ESTIMATE =
        Physical.MOTOR.getVoltage(
            Physical.CARRIAGE_MASS_KG * 9.81 * Physical.DRUM_RADIUS_METERS / Physical.GEAR_RATIO,
            0.0);

    /** Volts for each meter per second, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_SPEED_METERS_PER_SEC;

    // Where there are two numbers, the first is for the real robot and the second is for
    // simulation.
    /** Volts that cancel out gravity. */
    public static final TunableDouble KG = Tuning.gain("Elevator/kG", KG_ESTIMATE);

    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.gain("Elevator/kS", 0.0);

    /** Volts added for each meter per second of speed. */
    public static final TunableDouble KV = Tuning.gain("Elevator/kV", KV_ESTIMATE);

    /** Volts added for each meter of error. */
    public static final TunableDouble KP = Tuning.gain("Elevator/kP", 20.0, 40.0);

    /** Volts removed as the error shrinks. Raise it if the elevator overshoots. */
    public static final TunableDouble KD = Tuning.gain("Elevator/kD", 0.0);

    /** Fastest it is allowed to move. Start slow on a real robot. */
    public static final TunableDouble MAX_VELOCITY =
        Tuning.gain("Elevator/MaxVelocityMetersPerSec", 0.5, 0.8);

    /** How quickly it is allowed to speed up and slow down. */
    public static final TunableDouble MAX_ACCELERATION =
        Tuning.gain("Elevator/MaxAccelerationMetersPerSec2", 1.0, 3.0);
  }

  private ElevatorConstants() {}
}
