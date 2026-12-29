package first.robot.subsystems.arm;

import first.robot.util.Tuning;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.simulation.SingleJointedArmSim;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the arm. The sections are explained in {@link
 * first.robot.subsystems.roller.RollerConstants}. The CAN ID is in {@link first.robot.CanIds}.
 *
 * <p><b>Angles:</b> 0 degrees is straight out, level with the floor. 90 degrees is straight up.
 * Gravity compensation is wrong if you measure from anywhere else.
 */
public final class ArmConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    // TODO: Update these to match your arm.
    public static final DCMotor MOTOR = DCMotor.getNeo(1);

    /** Motor turns for one arm turn. More than 1 means the arm is slower than the motor. */
    public static final double GEAR_RATIO = 60.0;

    public static final double MASS_KG = UnitConversions.lbsToKilograms(6.0);

    /** Distance from the pivot to the end of the arm. */
    public static final double LENGTH_METERS = UnitConversions.inchesToMeters(20.0);

    /** How hard the arm is to turn. This formula is for weight spread evenly along the arm. */
    public static final double MOI_KG_M2 = SingleJointedArmSim.estimateMOI(LENGTH_METERS, MASS_KG);

    public static final double MIN_ANGLE_DEGREES = -20.0;
    public static final double MAX_ANGLE_DEGREES = 100.0;

    /** The arm must be at this angle when the robot turns on. */
    public static final double STARTING_ANGLE_DEGREES = 90.0;

    /** How far the arm moves for one motor turn. */
    public static final double DEGREES_PER_MOTOR_TURN = 360.0 / GEAR_RATIO;

    /** Fastest the arm can move with no weight on it. */
    public static final double MAX_SPEED_DEGREES_PER_SEC =
        Math.toDegrees(MOTOR.freeSpeed) / GEAR_RATIO;
  }

  /** How the motor controller is set up. */
  public static final class Motor {
    /** Change this if a positive voltage moves the arm down. */
    public static final boolean INVERTED = false;

    /** Protects the motor if the arm jams. Ask a mentor before raising it. */
    public static final int CURRENT_LIMIT_AMPS = 40;
  }

  /** Where you want the mechanism to go, in degrees. You can change these live. */
  public static final class Setpoints {
    public static final TunableDouble STOW = Tuning.number("Arm/StowDegrees", 90.0);
    public static final TunableDouble REACH = Tuning.number("Arm/ReachDegrees", 0.0);

    /** How close counts as "at the goal". */
    public static final TunableDouble TOLERANCE = Tuning.number("Arm/ToleranceDegrees", 2.0);
  }

  /** How it gets there. You can change these live. Tune kG first, then kV, then kP. */
  public static final class Gains {
    /** Volts needed to hold the arm level, estimated from its weight. */
    private static final double KG_ESTIMATE =
        Physical.MOTOR.getVoltage(
            Physical.MASS_KG * 9.81 * (Physical.LENGTH_METERS / 2.0) / Physical.GEAR_RATIO, 0.0);

    /** Volts for each degree per second, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_SPEED_DEGREES_PER_SEC;

    // Where there are two numbers, the first is for the real robot and the second is for
    // simulation.
    /** Volts that cancel out gravity when the arm is level. */
    public static final TunableDouble KG = Tuning.gain("Arm/kG", KG_ESTIMATE);

    /** Volts needed to just barely start moving. */
    public static final TunableDouble KS = Tuning.gain("Arm/kS", 0.0);

    /** Volts added for each degree per second of speed. */
    public static final TunableDouble KV = Tuning.gain("Arm/kV", KV_ESTIMATE);

    /** Volts added for each degree of error. */
    public static final TunableDouble KP = Tuning.gain("Arm/kP", 0.1, 0.2);

    /** Volts removed as the error shrinks. Raise it if the arm overshoots. */
    public static final TunableDouble KD = Tuning.gain("Arm/kD", 0.0);

    /** Fastest it is allowed to move. Start slow on a real robot. */
    public static final TunableDouble MAX_VELOCITY =
        Tuning.gain("Arm/MaxVelocityDegreesPerSec", 90.0, 270.0);

    /** How quickly it is allowed to speed up and slow down. */
    public static final TunableDouble MAX_ACCELERATION =
        Tuning.gain("Arm/MaxAccelerationDegreesPerSec2", 180.0, 540.0);
  }

  private ArmConstants() {}
}
