// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.subsystems.drive;

import first.robot.CanIds;
import first.robot.util.Tuning;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.tunable.TunableDouble;

/**
 * Every number for the swerve drive, set up for Thrifty Swerve Narrow modules with NEO drive motors
 * and Pulsar 775 steering motors.
 *
 * <p>The sections match the other mechanisms, plus {@link Corners} and {@link AutoDrive}.
 */
public final class DriveConstants {
  /** What you built. The simulator uses these, so better numbers make a better simulation. */
  public static final class Physical {
    // TODO: Measure your robot. These are between the centers of the wheels, not the frame.
    /** Distance between the left and right wheels. */
    public static final double TRACK_WIDTH_METERS = UnitConversions.inchesToMeters(26.5);

    /** Distance between the front and back wheels. */
    public static final double WHEEL_BASE_METERS = UnitConversions.inchesToMeters(26.5);

    /** Weight of the whole robot, with bumpers and battery. */
    public static final double ROBOT_MASS_KG = UnitConversions.lbsToKilograms(110.0);

    // TODO: Run the "Wheel Radius" auto to measure this. Wheels shrink as they wear.
    public static final double WHEEL_RADIUS_METERS = UnitConversions.inchesToMeters(2.0);

    // TODO: Find your pinion and second stage gear in the chart on ThriftyBot's product page.
    /** Drive motor turns for one wheel turn. 6.75 is a 12 tooth pinion and an 18 tooth gear. */
    public static final double DRIVE_GEAR_RATIO = 6.75;

    /** Steering motor turns for one module turn. The standard (not Narrow) module is 25. */
    public static final double TURN_GEAR_RATIO = 24.0;

    public static final DCMotor DRIVE_MOTOR = DCMotor.getNeo(1);

    /** WPILib has no Pulsar 775 yet, so these are the numbers from ThriftyBot's product page. */
    public static final DCMotor TURN_MOTOR =
        new DCMotor(
            12.0, // volts
            3.1, // stall torque, newton-meters
            189.0, // stall current, amps
            2.7, // free current, amps
            UnitConversions.rotationsPerMinuteToRadiansPerSecond(7500.0), // free speed
            1); // number of motors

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
    public static final int DRIVE_CURRENT_LIMIT_AMPS = 50;

    /**
     * The Pulsar 775 has no temperature sensor, so this limit is the only thing that keeps it from
     * overheating. Ask a mentor before raising it.
     */
    public static final int TURN_CURRENT_LIMIT_AMPS = 20;

    // TODO: Check both of these using docs/swerve-setup.md before driving.
    /** The steering motor must count up when the module turns counterclockwise, seen from above. */
    public static final boolean TURN_INVERTED = false;

    /** The Thrifty encoder must also count up when the module turns counterclockwise. */
    public static final boolean TURN_ENCODER_INVERTED = false;

    /** How often we read the wheels to track the robot's position, in times per second. */
    public static final double ODOMETRY_FREQUENCY_HZ = 200.0;
  }

  /**
   * Everything that is different about one corner of the robot.
   *
   * @param encoderPort Systemcore analog port the Thrifty encoder is plugged into
   * @param encoderOffset what the encoder reads when the wheel points straight forward
   * @param location where the wheel is. X is forward and Y is left.
   */
  public record Corner(
      int driveCanId,
      int turnCanId,
      int encoderPort,
      Rotation2d encoderOffset,
      Translation2d location) {}

  /** The four corners of the robot. */
  public static final class Corners {
    private static final double X = Physical.WHEEL_BASE_METERS / 2.0;
    private static final double Y = Physical.TRACK_WIDTH_METERS / 2.0;

    // TODO: Set the encoder ports, then the offsets. See docs/swerve-setup.md.
    public static final Corner FRONT_LEFT =
        new Corner(
            CanIds.FRONT_LEFT_DRIVE,
            CanIds.FRONT_LEFT_TURN,
            0,
            Rotation2d.fromRotations(0.0),
            new Translation2d(X, Y));

    public static final Corner FRONT_RIGHT =
        new Corner(
            CanIds.FRONT_RIGHT_DRIVE,
            CanIds.FRONT_RIGHT_TURN,
            1,
            Rotation2d.fromRotations(0.0),
            new Translation2d(X, -Y));

    public static final Corner BACK_LEFT =
        new Corner(
            CanIds.BACK_LEFT_DRIVE,
            CanIds.BACK_LEFT_TURN,
            2,
            Rotation2d.fromRotations(0.0),
            new Translation2d(-X, Y));

    public static final Corner BACK_RIGHT =
        new Corner(
            CanIds.BACK_RIGHT_DRIVE,
            CanIds.BACK_RIGHT_TURN,
            3,
            Rotation2d.fromRotations(0.0),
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
    // MAX, which works in motor turns. In simulation it runs in Java, which works in radians.

    // Where there are two numbers, the first is for the real robot and the second is for
    // simulation.
    public static final TunableDouble DRIVE_KS = Tuning.gain("Drive/DriveKs", 0.0);
    public static final TunableDouble DRIVE_KV = Tuning.gain("Drive/DriveKv", KV_ESTIMATE);
    public static final TunableDouble DRIVE_KP = Tuning.gain("Drive/DriveKp", 0.0, 0.05);
    public static final TunableDouble DRIVE_KD = Tuning.gain("Drive/DriveKd", 0.0);

    // TODO: Tune this on the robot. Lower it if the modules shake.
    public static final TunableDouble TURN_KP = Tuning.gain("Drive/TurnKp", 0.5, 8.0);
    public static final TunableDouble TURN_KD = Tuning.gain("Drive/TurnKd", 0.0);

    /** For turning the whole robot to an angle. */
    public static final TunableDouble HEADING_KP = Tuning.gain("Drive/HeadingKp", 5.0);

    public static final TunableDouble HEADING_KD = Tuning.gain("Drive/HeadingKd", 0.4);
  }

  /** How the robot drives to a spot by itself. You can change the gains live. */
  public static final class AutoDrive {
    /** Meters per second for each meter away from the target. */
    public static final TunableDouble POSITION_KP = Tuning.gain("Drive/AutoPositionKp", 3.0);

    /** Radians per second for each radian away from the target direction. */
    public static final TunableDouble ANGLE_KP = Tuning.gain("Drive/AutoAngleKp", 4.0);

    public static final TunableDouble MAX_SPEED =
        Tuning.gain("Drive/AutoMaxSpeedMetersPerSec", 1.5);
    public static final TunableDouble MAX_TURN_SPEED =
        Tuning.gain("Drive/AutoMaxTurnSpeedRadPerSec", 3.0);

    /** How close is close enough. */
    public static final double POSITION_TOLERANCE_METERS = 0.03;

    public static final double ANGLE_TOLERANCE_DEGREES = 2.0;

    /** Give up after this long, in case something is in the way. */
    public static final double TIMEOUT_SECONDS = 5.0;
  }

  private DriveConstants() {}
}
