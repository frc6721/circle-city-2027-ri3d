// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.subsystems.drive;

import first.robot.CanIds;
import first.robot.Constants;
import first.robot.util.Tuning;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the swerve drive, set up for Team 6721's 2026 robot: SDS MK4i modules with a NEO
 * for driving and a NEO for steering.
 *
 * <p>The numbers are from their DriveConstants.java (branch "iri", commit e82508c).
 *
 * <p>The sections match the other mechanisms, plus {@link Corners} and {@link AutoDrive}.
 */
public final class DriveConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    // TODO: Measure these with a tape measure. They are between the centers of the wheels, not the
    // frame. Team 6721 swaps the two names in their code, but the wheels are in the same places.
    /** Distance between the left and right wheels. */
    public static final double TRACK_WIDTH_METERS = UnitConversions.inchesToMeters(26.0);

    /** Distance between the front and back wheels. */
    public static final double WHEEL_BASE_METERS = UnitConversions.inchesToMeters(20.75);

    /** Weight of the whole robot, with bumpers and battery. Only the simulator uses this. */
    public static final double ROBOT_MASS_KG = 37.0;

    // TODO: Run the "Wheel Radius" auto to measure this. Wheels shrink as they wear.
    public static final double WHEEL_RADIUS_METERS = UnitConversions.inchesToMeters(2.0);

    /** Drive motor turns for one wheel turn. */
    public static final double DRIVE_GEAR_RATIO = 6.75;

    /**
     * Steering motor turns for one module turn. The robot steers with the encoder on the module, so
     * a small mistake here can't point a wheel the wrong way.
     */
    public static final double TURN_GEAR_RATIO = 155.0 / 7.0;

    public static final DCMotor DRIVE_MOTOR = DCMotor.getNeo(1);
    public static final DCMotor TURN_MOTOR = DCMotor.getNeo(1);

    /** How hard it is for one drive motor to speed up its quarter of the robot. */
    public static final double DRIVE_MOI_KG_M2 =
        ROBOT_MASS_KG / 4.0 * WHEEL_RADIUS_METERS * WHEEL_RADIUS_METERS;

    /** How hard it is to turn one module. This estimate is from AdvantageKit's template. */
    public static final double TURN_MOI_KG_M2 = 0.004;

    /** Fastest a wheel can spin with nothing touching it. */
    public static final double MAX_WHEEL_RAD_PER_SEC = DRIVE_MOTOR.freeSpeed / DRIVE_GEAR_RATIO;

    /** 90% of the fastest possible speed, so there is always some voltage left for steering. */
    public static final double MAX_SPEED_METERS_PER_SEC =
        0.9 * MAX_WHEEL_RAD_PER_SEC * WHEEL_RADIUS_METERS;

    /** Distance from the center of the robot to each wheel. */
    public static final double DRIVE_BASE_RADIUS_METERS =
        Math.hypot(TRACK_WIDTH_METERS / 2.0, WHEEL_BASE_METERS / 2.0);

    public static final double MAX_ANGULAR_SPEED_RAD_PER_SEC =
        MAX_SPEED_METERS_PER_SEC / DRIVE_BASE_RADIUS_METERS;
  }

  /** How the motor controllers are set up. */
  public static final class Motor {
    public static final int DRIVE_CURRENT_LIMIT_AMPS = 40;
    public static final int TURN_CURRENT_LIMIT_AMPS = 20;

    // TODO: Check both of these using docs/swerve-setup.md before driving.
    /** The steering motor must count up when the module turns counterclockwise, seen from above. */
    public static final boolean TURN_INVERTED = true;

    /** The encoder on the module must also count up when the module turns counterclockwise. */
    public static final boolean TURN_ENCODER_INVERTED = false;

    /** How often we read the wheels to track the robot's position, in times per second. */
    public static final double ODOMETRY_FREQUENCY_HZ = 100.0;
  }

  /**
   * Everything that is different about one corner of the robot.
   *
   * @param encoderOffset what the encoder reads when the wheel points straight forward
   * @param location where the wheel is. X is forward and Y is left.
   */
  public record Corner(
      int driveCanId, int turnCanId, Rotation2d encoderOffset, Translation2d location) {}

  /** The four corners of the robot. */
  public static final class Corners {
    private static final double X = Physical.WHEEL_BASE_METERS / 2.0;
    private static final double Y = Physical.TRACK_WIDTH_METERS / 2.0;

    // Team 6721 measured these offsets, in radians. An offset changes when a module or its encoder
    // is taken apart.
    // TODO: Check all four using docs/swerve-setup.md before driving.
    public static final Corner FRONT_LEFT =
        new Corner(
            CanIds.FRONT_LEFT_DRIVE,
            CanIds.FRONT_LEFT_TURN,
            Rotation2d.fromRadians(-2.726169),
            new Translation2d(X, Y));

    /** Their older "main" branch has -2.759878 here, so check this corner first. */
    public static final Corner FRONT_RIGHT =
        new Corner(
            CanIds.FRONT_RIGHT_DRIVE,
            CanIds.FRONT_RIGHT_TURN,
            Rotation2d.fromRadians(-1.520),
            new Translation2d(X, -Y));

    public static final Corner BACK_LEFT =
        new Corner(
            CanIds.BACK_LEFT_DRIVE,
            CanIds.BACK_LEFT_TURN,
            Rotation2d.fromRadians(-0.0965),
            new Translation2d(-X, Y));

    public static final Corner BACK_RIGHT =
        new Corner(
            CanIds.BACK_RIGHT_DRIVE,
            CanIds.BACK_RIGHT_TURN,
            Rotation2d.fromRadians(-1.020192),
            new Translation2d(-X, -Y));

    /** Where the wheels are, in the order the rest of the code expects. */
    public static final Translation2d[] LOCATIONS = {
      FRONT_LEFT.location(), FRONT_RIGHT.location(), BACK_LEFT.location(), BACK_RIGHT.location()
    };
  }

  /** How it gets there. You can change these live. */
  public static final class Gains {
    /** Volts per rad/sec of wheel speed, estimated from the motor and gear ratio. */
    private static final double KV_ESTIMATE = 12.0 / Physical.MAX_WHEEL_RAD_PER_SEC;

    // The real and simulated P gains use different units. On the robot, PID runs inside the SPARK
    // MAX, which works in turns. In simulation it runs in Java, which works in radians.
    // Where there are two numbers, the first is real and the second is for simulation.
    public static final TunableDouble DRIVE_KS = Tuning.gain("Drive/DriveKs", 0.1631, 0.0);
    public static final TunableDouble DRIVE_KV = Tuning.gain("Drive/DriveKv", 0.1358, KV_ESTIMATE);
    public static final TunableDouble DRIVE_KP = Tuning.gain("Drive/DriveKp", 0.0, 0.05);
    public static final TunableDouble DRIVE_KD = Tuning.gain("Drive/DriveKd", 0.0);

    /**
     * Team 6721 uses 3.5 for each radian. The SPARK MAX now works in full turns, and one turn is 2
     * pi radians. Lower this if the modules shake.
     */
    public static final TunableDouble TURN_KP =
        Tuning.gain("Drive/TurnKp", 3.5 * 2.0 * Math.PI, 8.0);

    public static final TunableDouble TURN_KD = Tuning.gain("Drive/TurnKd", 0.0);

    /** For turning the whole robot to an angle. */
    public static final TunableDouble HEADING_KP = Tuning.gain("Drive/HeadingKp", 5.0);

    public static final TunableDouble HEADING_KD = Tuning.gain("Drive/HeadingKd", 0.5);
  }

  /** How fast the robot may go. Where there are two numbers, the first is for first tests. */
  public static final class Limits {
    /** Fastest the driver can drive. */
    public static final double MAX_SPEED_METERS_PER_SEC =
        Constants.SLOW_FOR_FIRST_TESTS ? 1.0 : Physical.MAX_SPEED_METERS_PER_SEC;

    /** Fastest the driver can turn the robot. */
    public static final double MAX_TURN_RAD_PER_SEC =
        Constants.SLOW_FOR_FIRST_TESTS ? 1.5 : Physical.MAX_ANGULAR_SPEED_RAD_PER_SEC;

    /** Fastest the robot turns by itself to aim, and how quickly it speeds up. */
    public static final double AIM_TURN_RAD_PER_SEC = Constants.SLOW_FOR_FIRST_TESTS ? 1.5 : 8.0;

    public static final double AIM_TURN_RAD_PER_SEC2 = Constants.SLOW_FOR_FIRST_TESTS ? 5.0 : 20.0;
  }

  /** How the robot drives to a spot by itself. You can change the gains live. */
  public static final class AutoDrive {
    /** Meters per second for each meter away from the target. */
    public static final TunableDouble POSITION_KP = Tuning.gain("Drive/AutoPositionKp", 3.0);

    /** Radians per second for each radian away from the target direction. */
    public static final TunableDouble ANGLE_KP = Tuning.gain("Drive/AutoAngleKp", 4.0);

    public static final TunableDouble MAX_SPEED =
        Tuning.gain("Drive/AutoMaxSpeedMetersPerSec", Constants.SLOW_FOR_FIRST_TESTS ? 1.0 : 1.5);
    public static final TunableDouble MAX_TURN_SPEED =
        Tuning.gain("Drive/AutoMaxTurnSpeedRadPerSec", Constants.SLOW_FOR_FIRST_TESTS ? 1.5 : 3.0);

    /** How close is close enough. */
    public static final double POSITION_TOLERANCE_METERS = 0.03;

    public static final double ANGLE_TOLERANCE_DEGREES = 2.0;

    /** Give up after this long, in case something is in the way. */
    public static final double TIMEOUT_SECONDS = 5.0;
  }

  private DriveConstants() {}
}
