package first.robot.util;

import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.flywheel.Flywheel;
import first.robot.subsystems.flywheel.FlywheelConstants;
import first.robot.subsystems.intakeslide.IntakeSlide;
import first.robot.subsystems.intakeslide.IntakeSlideConstants;
import java.util.ArrayList;
import java.util.List;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Pose3d;
import org.wpilib.math.geometry.Rotation3d;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.geometry.Translation3d;
import org.wpilib.math.util.UnitConversions;

/**
 * Draws the big dumper in AdvantageScope's 3D field: the moving intake, and the path a ball would
 * take.
 *
 * <p>This doesn't control anything. It is a subsystem only so that {@link #periodic} runs.
 */
public class BigDumperView extends SubsystemBase {
  /** Where the intake is attached when it is all the way in. This matches the 3D model. */
  private static final double INTAKE_HEIGHT_METERS = 0.23;

  /** Below this speed the ball path is hidden. */
  private static final double MIN_RPM = 1000.0;

  private static final double GRAVITY = 9.81;
  private static final double SECONDS_BETWEEN_POINTS = 0.05;

  private final Drive drive;
  private final IntakeSlide intakeSlide;
  private final Flywheel flywheel;

  public BigDumperView(Drive drive, IntakeSlide intakeSlide, Flywheel flywheel) {
    this.drive = drive;
    this.intakeSlide = intakeSlide;
    this.flywheel = flywheel;
  }

  @Override
  public void periodic() {
    // The order matters: model_0.glb is the intake, and model_1.glb is the climber hook, which
    // doesn't move
    Logger.recordOutput("BigDumper/ModelParts", new Pose3d[] {getIntakePose(), new Pose3d()});
    Logger.recordOutput(
        "BigDumper/BallPath", getBallPath(drive.getPose(), flywheel.getVelocityRpm()));
  }

  private Pose3d getIntakePose() {
    double slope = Math.toRadians(IntakeSlideConstants.Physical.SLOPE_DEGREES);
    double extension = intakeSlide.getExtensionMeters();
    return new Pose3d(
        extension * Math.cos(slope),
        0.0,
        INTAKE_HEIGHT_METERS - extension * Math.sin(slope),
        new Rotation3d(0.0, slope, 0.0));
  }

  /** Guesses the path of a ball. It ignores air, and assumes the robot isn't moving. */
  static Translation3d[] getBallPath(Pose2d robot, double flywheelRpm) {
    List<Translation3d> path = new ArrayList<>();
    if (flywheelRpm < MIN_RPM) {
      return new Translation3d[0];
    }

    double wheelEdgeSpeed =
        UnitConversions.rotationsPerMinuteToRadiansPerSecond(flywheelRpm)
            * FlywheelConstants.Physical.RADIUS_METERS;
    double ballSpeed = wheelEdgeSpeed * FlywheelConstants.Physical.BALL_SPEED_FRACTION;
    double launchAngle = Math.toRadians(FlywheelConstants.Physical.LAUNCH_ANGLE_DEGREES);
    double backwardSpeed = ballSpeed * Math.cos(launchAngle);
    double upwardSpeed = ballSpeed * Math.sin(launchAngle);

    double height = FlywheelConstants.Physical.LAUNCH_HEIGHT_METERS;
    for (double time = 0.0; height > 0.0; time += SECONDS_BETWEEN_POINTS) {
      // Where the ball is compared to the robot, and then on the field
      Translation2d fromRobot =
          new Translation2d(FlywheelConstants.Physical.LAUNCH_X_METERS - backwardSpeed * time, 0.0);
      Translation2d onField = robot.getTranslation().plus(fromRobot.rotateBy(robot.getRotation()));
      path.add(new Translation3d(onField.getX(), onField.getY(), height));

      double nextTime = time + SECONDS_BETWEEN_POINTS;
      height =
          FlywheelConstants.Physical.LAUNCH_HEIGHT_METERS
              + upwardSpeed * nextTime
              - 0.5 * GRAVITY * nextTime * nextTime;
    }
    return path.toArray(new Translation3d[0]);
  }
}
