package first.robot.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import first.robot.subsystems.flywheel.FlywheelConstants.ShotTable;
import org.junit.jupiter.api.Test;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Translation3d;
import org.wpilib.math.util.UnitConversions;

/** Checks that the ball path we draw agrees with the shot table. */
class BallPathTest {
  private static final double HUB_HEIGHT_METERS = UnitConversions.inchesToMeters(72.0);
  private static final double HUB_RADIUS_METERS = UnitConversions.inchesToMeters(41.7 / 2.0);

  @Test
  void everyShotInTheTableLandsInTheHub() {
    // Put the robot at (0, 0) with its back toward -X, so the hub is straight along -X
    Pose2d robot = new Pose2d(0.0, 0.0, Rotation2d.ZERO);
    for (double inches = 90.0; inches <= 171.0; inches += 9.0) {
      double distance = UnitConversions.inchesToMeters(inches);
      Translation3d[] path = BigDumperView.getBallPath(robot, ShotTable.getRpm(distance));
      assertEquals(distance, distanceWhenFallingIn(path), HUB_RADIUS_METERS, inches + " inches");
    }
  }

  /** How far away the ball is when it comes down through the top of the hub. */
  private static double distanceWhenFallingIn(Translation3d[] path) {
    for (int i = path.length - 1; i >= 0; i--) {
      if (path[i].getZ() > HUB_HEIGHT_METERS) {
        return -path[i].getX();
      }
    }
    throw new AssertionError("The ball never got as high as the hub");
  }
}
