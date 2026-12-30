package first.robot.util;

import java.util.Optional;
import org.wpilib.driverstation.Alliance;
import org.wpilib.driverstation.MatchState;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Translation2d;

/**
 * Where our hub is, and how to face it. The hub is the goal in the 2026 game, REBUILT.
 *
 * <p>(0, 0) is the center of the field, and X points toward the blue alliance.
 */
public final class Hub {
  // TODO: After kickoff, change this to the position of your goal.
  private static final double DISTANCE_FROM_FIELD_CENTER_METERS = 3.65;

  /** The center of our alliance's hub. */
  public static Translation2d getCenter() {
    return new Translation2d(DISTANCE_FROM_FIELD_CENTER_METERS, getOurSide());
  }

  public static double getDistanceMeters(Pose2d robot) {
    return robot.getTranslation().getDistance(getCenter());
  }

  /** The direction to face so the shooter, on the back of the robot, points at the hub. */
  public static Rotation2d getShootingDirection(Pose2d robot) {
    Translation2d hubToRobot = robot.getTranslation().minus(getCenter());
    return new Rotation2d(Math.atan2(hubToRobot.getY(), hubToRobot.getX()));
  }

  /** How many degrees the robot has to turn before the shooter points at the hub. */
  public static double getAimErrorDegrees(Pose2d robot) {
    return Math.abs(getShootingDirection(robot).minus(robot.getRotation()).getDegrees());
  }

  /**
   * A spot on our side of the hub, with the shooter pointing at it.
   *
   * @param distanceMeters how far the robot's center is from the hub's center
   * @param angle 0 degrees is straight toward our drivers, and positive is counterclockwise
   */
  public static Pose2d getShootingPose(double distanceMeters, Rotation2d angle) {
    Rotation2d direction = getOurSide().plus(angle);
    return new Pose2d(getCenter().plus(new Translation2d(distanceMeters, direction)), direction);
  }

  /** The direction from the center of the field to our drivers. */
  private static Rotation2d getOurSide() {
    boolean isBlue = MatchState.getAlliance().equals(Optional.of(Alliance.BLUE));
    return isBlue ? Rotation2d.ZERO : Rotation2d.PI;
  }

  private Hub() {}
}
