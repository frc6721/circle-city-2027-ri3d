package first.robot.autos;

import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.drive.DriveConstants.AutoDrive;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.kinematics.ChassisVelocities;

/**
 * Drives in a straight line to a spot on the field. It can't steer around things in the way.
 *
 * <p>A "pose" is a position plus the direction the robot is facing.
 */
public final class DriveToPose {
  /**
   * Drives to a pose and stops there. It also gives up after a few seconds, so a robot that gets
   * stuck on something can move on to the rest of the auto.
   */
  public static Command driveToPose(Drive drive, Pose2d target) {
    return Commands.run(() -> driveToward(drive, target), drive)
        .until(() -> isAt(drive.getPose(), target))
        .withTimeout(AutoDrive.TIMEOUT_SECONDS)
        .finallyDo(drive::stop)
        .withName("Auto_DriveToPose");
  }

  private static void driveToward(Drive drive, Pose2d target) {
    Pose2d robot = drive.getPose();
    Logger.recordOutput("Autos/DriveToPoseTarget", target);

    // The farther away we are, the faster we go, up to a limit
    Translation2d toTarget = target.getTranslation().minus(robot.getTranslation());
    double distance = toTarget.getNorm();
    double speed = Math.min(AutoDrive.POSITION_KP.get() * distance, AutoDrive.MAX_SPEED.get());

    // Split that speed into its X and Y parts, so the robot moves straight at the target
    double xSpeed = 0.0;
    double ySpeed = 0.0;
    if (distance > 1e-6) {
      xSpeed = speed * toTarget.getX() / distance;
      ySpeed = speed * toTarget.getY() / distance;
    }

    // Turn toward the target direction the same way
    double angleError = target.getRotation().minus(robot.getRotation()).getRadians();
    double turnSpeed =
        Math.clamp(
            AutoDrive.ANGLE_KP.get() * angleError,
            -AutoDrive.MAX_TURN_SPEED.get(),
            AutoDrive.MAX_TURN_SPEED.get());

    drive.runVelocity(
        new ChassisVelocities(xSpeed, ySpeed, turnSpeed).toRobotRelative(robot.getRotation()));
  }

  private static boolean isAt(Pose2d robot, Pose2d target) {
    double distance = robot.getTranslation().getDistance(target.getTranslation());
    double angleError = Math.abs(robot.getRotation().minus(target.getRotation()).getDegrees());
    return distance < AutoDrive.POSITION_TOLERANCE_METERS
        && angleError < AutoDrive.ANGLE_TOLERANCE_DEGREES;
  }

  private DriveToPose() {}
}
