// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.subsystems.drive;

import first.robot.Constants;
import first.robot.Constants.Mode;
import first.robot.subsystems.drive.DriveConstants.Corners;
import first.robot.subsystems.drive.DriveConstants.Limits;
import first.robot.subsystems.drive.DriveConstants.Physical;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import org.littletonrobotics.junction.AutoLogOutput;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.command2.sysid.SysIdRoutine;
import org.wpilib.driverstation.RobotState;
import org.wpilib.math.estimator.SwerveDrivePoseEstimator;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Twist2d;
import org.wpilib.math.kinematics.ChassisVelocities;
import org.wpilib.math.kinematics.SwerveDriveKinematics;
import org.wpilib.math.kinematics.SwerveModulePosition;
import org.wpilib.math.kinematics.SwerveModuleVelocity;
import org.wpilib.math.linalg.Matrix;
import org.wpilib.math.numbers.N1;
import org.wpilib.math.numbers.N3;
import org.wpilib.units.Units;
import org.wpilib.util.Alert;
import org.wpilib.util.UsageReporting;

public class Drive extends SubsystemBase {
  static final Lock odometryLock = new ReentrantLock();
  private final GyroIO gyroIO;
  private final GyroIOInputsAutoLogged gyroInputs = new GyroIOInputsAutoLogged();
  private final Module[] modules = new Module[4]; // FL, FR, BL, BR
  private final SysIdRoutine sysId;
  private final Alert gyroDisconnectedAlert =
      new Alert("Disconnected gyro, using kinematics as fallback.", Alert.Level.HIGH);

  private SwerveDriveKinematics kinematics = new SwerveDriveKinematics(Corners.LOCATIONS);
  private Rotation2d rawGyroRotation = Rotation2d.ZERO;
  private SwerveModulePosition[] lastModulePositions = // For delta tracking
      new SwerveModulePosition[] {
        new SwerveModulePosition(),
        new SwerveModulePosition(),
        new SwerveModulePosition(),
        new SwerveModulePosition()
      };
  private SwerveDrivePoseEstimator poseEstimator =
      new SwerveDrivePoseEstimator(kinematics, rawGyroRotation, lastModulePositions, Pose2d.ZERO);

  public Drive(
      GyroIO gyroIO,
      ModuleIO flModuleIO,
      ModuleIO frModuleIO,
      ModuleIO blModuleIO,
      ModuleIO brModuleIO) {
    this.gyroIO = gyroIO;
    modules[0] = new Module(flModuleIO, 0);
    modules[1] = new Module(frModuleIO, 1);
    modules[2] = new Module(blModuleIO, 2);
    modules[3] = new Module(brModuleIO, 3);

    // Usage reporting for swerve template
    UsageReporting.reportUsage("AdvantageKit/Template/SparkSwerve", "");

    // Start odometry thread
    SparkOdometryThread.getInstance().start();

    // Configure SysId
    sysId =
        new SysIdRoutine(
            new SysIdRoutine.Config(
                null,
                null,
                null,
                state -> Logger.recordOutput("Drive/SysIdState", state.toString())),
            new SysIdRoutine.Mechanism(
                voltage -> runCharacterization(voltage.in(Units.Volts)), null, this));
  }

  @Override
  public void periodic() {
    odometryLock.lock(); // Prevents odometry updates while reading data
    try {
      gyroIO.updateInputs(gyroInputs);
      Logger.processInputs("Drive/Gyro", gyroInputs);
      for (var module : modules) {
        module.periodic();
      }
    } finally {
      odometryLock.unlock();
    }

    // Stop moving when disabled
    if (RobotState.isDisabled()) {
      for (var module : modules) {
        module.stop();
      }
    }

    // Log empty setpoint velocities when disabled
    if (RobotState.isDisabled()) {
      Logger.recordOutput("SwerveModuleVelocities/Setpoints", new SwerveModuleVelocity[] {});
      Logger.recordOutput(
          "SwerveModuleVelocities/SetpointsOptimized", new SwerveModuleVelocity[] {});
    }

    // Update odometry
    double[] sampleTimestamps =
        modules[0].getOdometryTimestamps(); // All signals are sampled together
    int sampleCount = sampleTimestamps.length;
    for (int i = 0; i < sampleCount; i++) {
      // Read wheel positions and deltas from each module
      SwerveModulePosition[] modulePositions = new SwerveModulePosition[4];
      SwerveModulePosition[] moduleDeltas = new SwerveModulePosition[4];
      for (int moduleIndex = 0; moduleIndex < 4; moduleIndex++) {
        modulePositions[moduleIndex] = modules[moduleIndex].getOdometryPositions()[i];
        moduleDeltas[moduleIndex] =
            new SwerveModulePosition(
                modulePositions[moduleIndex].distance - lastModulePositions[moduleIndex].distance,
                modulePositions[moduleIndex].angle);
        lastModulePositions[moduleIndex] = modulePositions[moduleIndex];
      }

      // Update gyro angle
      if (gyroInputs.connected && gyroInputs.odometryYawPositions.length == sampleCount) {
        // Use the real gyro angle
        rawGyroRotation = gyroInputs.odometryYawPositions[i];
      } else {
        // Use the angle delta from the kinematics and module deltas
        Twist2d twist = kinematics.toTwist2d(moduleDeltas);
        rawGyroRotation = rawGyroRotation.plus(new Rotation2d(twist.dtheta));
      }

      // Apply update
      poseEstimator.updateWithTime(sampleTimestamps[i], rawGyroRotation, modulePositions);
    }

    // If one motor controller stops responding we get no samples, but the gyro still works. Keep
    // using it, so the robot still knows which way it is facing.
    if (sampleCount == 0 && gyroInputs.connected) {
      rawGyroRotation = gyroInputs.yawPosition;
      poseEstimator.update(rawGyroRotation, getModulePositions());
    }

    // Update gyro alert
    gyroDisconnectedAlert.set(!gyroInputs.connected && Constants.currentMode != Mode.SIM);
  }

  /**
   * Runs the drive at the desired velocity.
   *
   * @param velocities Velocities in meters/sec
   */
  public void runVelocity(ChassisVelocities velocities) {
    // Calculate module setpoints
    ChassisVelocities discreteChassisVelocities = velocities.discretize(Constants.loopPeriodSecs);
    SwerveModuleVelocity[] setpointVelocities =
        kinematics.toSwerveModuleVelocities(discreteChassisVelocities);
    setpointVelocities =
        SwerveDriveKinematics.desaturateWheelVelocities(
            setpointVelocities,
            velocities,
            Physical.MAX_SPEED_METERS_PER_SEC,
            Physical.MAX_SPEED_METERS_PER_SEC,
            Physical.MAX_ANGULAR_SPEED_RAD_PER_SEC);

    // Log unoptimized setpoints
    Logger.recordOutput("SwerveModuleVelocities/Setpoints", setpointVelocities);
    Logger.recordOutput("SwerveChassisVelocities/Setpoints", discreteChassisVelocities);

    // Send setpoints to modules
    SwerveModuleVelocity[] optimizedSetpointVelocities = new SwerveModuleVelocity[4];
    for (int i = 0; i < 4; i++) {
      optimizedSetpointVelocities[i] = modules[i].runVelocity(setpointVelocities[i]);
    }

    // Log optimized setpoints
    Logger.recordOutput("SwerveModuleVelocities/SetpointsOptimized", optimizedSetpointVelocities);
  }

  /** Runs the drive in a straight line with the specified drive output. */
  public void runCharacterization(double output) {
    for (int i = 0; i < 4; i++) {
      modules[i].runCharacterization(output);
    }
  }

  /** Runs only one drive motor at a steady voltage, to check which way it turns. */
  public Command checkDriveMotor(int moduleIndex, double volts) {
    return checkModule(moduleIndex, volts, 0.0).withName("Drive_CheckDriveMotor");
  }

  /** Runs only one steering motor at a steady voltage, to check which way it turns. */
  public Command checkTurnMotor(int moduleIndex, double volts) {
    return checkModule(moduleIndex, 0.0, volts).withName("Drive_CheckTurnMotor");
  }

  private Command checkModule(int moduleIndex, double driveVolts, double turnVolts) {
    return runEnd(
        () -> {
          for (int i = 0; i < 4; i++) {
            boolean checking = i == moduleIndex;
            modules[i].runVolts(checking ? driveVolts : 0.0, checking ? turnVolts : 0.0);
          }
        },
        () -> modules[moduleIndex].stop());
  }

  /** Stops the drive. */
  public void stop() {
    runVelocity(new ChassisVelocities());
  }

  /**
   * Stops the drive and turns the modules to an X arrangement to resist movement. The modules will
   * return to their normal orientations the next time a nonzero velocity is requested.
   */
  public void stopWithX() {
    Rotation2d[] headings = new Rotation2d[4];
    for (int i = 0; i < 4; i++) {
      headings[i] = Corners.LOCATIONS[i].getAngle().orElse(Rotation2d.ZERO);
    }
    kinematics.resetHeadings(headings);
    stop();
  }

  /** Returns a command to run a quasistatic test in the specified direction. */
  public Command sysIdQuasistatic(SysIdRoutine.Direction direction) {
    return run(() -> runCharacterization(0.0))
        .withTimeout(1.0)
        .andThen(sysId.quasistatic(direction))
        .withName(
            "SysIdQuasistatic"
                + (direction == SysIdRoutine.Direction.FORWARD ? "Forward" : "Reverse"));
  }

  /** Returns a command to run a dynamic test in the specified direction. */
  public Command sysIdDynamic(SysIdRoutine.Direction direction) {
    return run(() -> runCharacterization(0.0))
        .withTimeout(1.0)
        .andThen(sysId.dynamic(direction))
        .withName(
            "SysIdDynamic" + (direction == SysIdRoutine.Direction.FORWARD ? "Forward" : "Reverse"));
  }

  /** Returns the module velocities (turn angles and drive velocities) for all of the modules. */
  @AutoLogOutput(key = "SwerveModuleVelocities/Measured")
  private SwerveModuleVelocity[] getModuleVelocities() {
    SwerveModuleVelocity[] velocities = new SwerveModuleVelocity[4];
    for (int i = 0; i < 4; i++) {
      velocities[i] = modules[i].getVelocity();
    }
    return velocities;
  }

  /** Returns the module positions (turn angles and drive positions) for all of the modules. */
  private SwerveModulePosition[] getModulePositions() {
    SwerveModulePosition[] positions = new SwerveModulePosition[4];
    for (int i = 0; i < 4; i++) {
      positions[i] = modules[i].getPosition();
    }
    return positions;
  }

  /** Returns the measured chassis speeds of the robot. */
  @AutoLogOutput(key = "SwerveChassisVelocities/Measured")
  private ChassisVelocities getChassisVelocities() {
    return kinematics.toChassisVelocities(getModuleVelocities());
  }

  /** Returns the position of each module in radians. */
  public double[] getWheelRadiusCharacterizationPositions() {
    double[] values = new double[4];
    for (int i = 0; i < 4; i++) {
      values[i] = modules[i].getWheelRadiusCharacterizationPosition();
    }
    return values;
  }

  /** Returns the average velocity of the modules in rad/sec. */
  public double getFFCharacterizationVelocity() {
    double output = 0.0;
    for (int i = 0; i < 4; i++) {
      output += modules[i].getFFCharacterizationVelocity() / 4.0;
    }
    return output;
  }

  /** Returns the current odometry pose. */
  @AutoLogOutput(key = "Odometry/Robot")
  public Pose2d getPose() {
    return poseEstimator.getEstimatedPosition();
  }

  /** Returns the current odometry rotation. */
  public Rotation2d getRotation() {
    return getPose().getRotation();
  }

  /** Resets the current odometry pose. */
  public void setPose(Pose2d pose) {
    poseEstimator.resetPosition(rawGyroRotation, getModulePositions(), pose);
  }

  /** Adds a new timestamped vision measurement. */
  public void addVisionMeasurement(
      Pose2d visionRobotPoseMeters,
      double timestampSeconds,
      Matrix<N3, N1> visionMeasurementStdDevs) {
    poseEstimator.addVisionMeasurement(
        visionRobotPoseMeters, timestampSeconds, visionMeasurementStdDevs);
  }

  /** Returns the fastest the driver can drive, in meters per sec. */
  public double getMaxLinearSpeedMetersPerSec() {
    return Limits.MAX_SPEED_METERS_PER_SEC;
  }

  /** Returns the fastest the driver can turn, in radians per sec. */
  public double getMaxAngularSpeedRadPerSec() {
    return Limits.MAX_TURN_RAD_PER_SEC;
  }
}
