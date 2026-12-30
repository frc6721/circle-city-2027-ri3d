// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.subsystems.drive;

import static first.robot.subsystems.drive.DriveConstants.Physical.WHEEL_RADIUS_METERS;

import org.littletonrobotics.junction.Logger;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.kinematics.SwerveModulePosition;
import org.wpilib.math.kinematics.SwerveModuleVelocity;
import org.wpilib.util.Alert;

public class Module {
  private static final double COMPARE_EVERY_RAD = Math.PI / 4.0;
  private static final double MAX_DISAGREEMENT_DEGREES = 15.0;

  private final ModuleIO io;
  private final ModuleIOInputsAutoLogged inputs = new ModuleIOInputsAutoLogged();
  private final int index;

  private final Alert driveDisconnectedAlert;
  private final Alert turnDisconnectedAlert;
  private final Alert encodersDisagreeAlert;

  /** Where both steering encoders were the last time we compared them. */
  private Rotation2d comparedPosition = null;

  private double comparedMotorPositionRad = 0.0;
  private SwerveModulePosition[] odometryPositions = new SwerveModulePosition[] {};

  public Module(ModuleIO io, int index) {
    this.io = io;
    this.index = index;
    driveDisconnectedAlert =
        new Alert(
            "Disconnected drive motor on module " + Integer.toString(index) + ".",
            Alert.Level.HIGH);
    turnDisconnectedAlert =
        new Alert(
            "Disconnected turn motor on module " + Integer.toString(index) + ".", Alert.Level.HIGH);
    encodersDisagreeAlert =
        new Alert(
            "The two steering encoders disagree on module "
                + Integer.toString(index)
                + ". Check the wire from the module's encoder, then the inversion settings.",
            Alert.Level.HIGH);
  }

  public void periodic() {
    io.updateInputs(inputs);
    Logger.processInputs("Drive/Module" + Integer.toString(index), inputs);

    // Calculate positions for odometry
    int sampleCount = inputs.odometryTimestamps.length; // All signals are sampled together
    odometryPositions = new SwerveModulePosition[sampleCount];
    for (int i = 0; i < sampleCount; i++) {
      double positionMeters = inputs.odometryDrivePositionsRad[i] * WHEEL_RADIUS_METERS;
      Rotation2d angle = inputs.odometryTurnPositions[i];
      odometryPositions[i] = new SwerveModulePosition(positionMeters, angle);
    }

    // Update alerts
    driveDisconnectedAlert.set(!inputs.driveConnected);
    turnDisconnectedAlert.set(!inputs.turnConnected);
    compareSteeringEncoders();
  }

  /**
   * The encoder on the module and the one inside the motor should always turn the same amount. If
   * they don't, one of them has a bad wire or counts backward, and the wheel may never stop
   * turning.
   */
  private void compareSteeringEncoders() {
    if (comparedPosition == null) {
      comparedPosition = inputs.turnPosition;
      comparedMotorPositionRad = inputs.turnMotorPositionRad;
    }
    double motorMovedRad = inputs.turnMotorPositionRad - comparedMotorPositionRad;
    if (Math.abs(motorMovedRad) < COMPARE_EVERY_RAD) {
      return;
    }
    Rotation2d moduleMoved = inputs.turnPosition.minus(comparedPosition);
    double differenceDegrees = moduleMoved.minus(new Rotation2d(motorMovedRad)).getDegrees();
    // One very big step means the motor controller lost power, not that an encoder is bad
    if (Math.abs(motorMovedRad) < Math.PI) {
      encodersDisagreeAlert.set(Math.abs(differenceDegrees) > MAX_DISAGREEMENT_DEGREES);
    }
    comparedPosition = inputs.turnPosition;
    comparedMotorPositionRad = inputs.turnMotorPositionRad;
  }

  /** Runs the module with the specified setpoint velocity. Returns the optimized velocity. */
  public SwerveModuleVelocity runVelocity(SwerveModuleVelocity velocity) {
    // Optimize velocity setpoint
    velocity = velocity.optimize(getAngle());
    velocity = velocity.cosineScale(inputs.turnPosition);

    // Apply setpoints
    io.setDriveVelocity(velocity.velocity / WHEEL_RADIUS_METERS);
    io.setTurnPosition(velocity.angle);

    // Return optimized velocity
    return velocity;
  }

  /** Runs the module with the specified output while controlling to zero degrees. */
  public void runCharacterization(double output) {
    io.setDriveOpenLoop(output);
    io.setTurnPosition(Rotation2d.ZERO);
  }

  /** Disables all outputs to motors. */
  public void stop() {
    io.setDriveOpenLoop(0.0);
    io.setTurnOpenLoop(0.0);
  }

  /** Returns the current turn angle of the module. */
  public Rotation2d getAngle() {
    return inputs.turnPosition;
  }

  /** Returns the current drive position of the module in meters. */
  public double getPositionMeters() {
    return inputs.drivePositionRad * WHEEL_RADIUS_METERS;
  }

  /** Returns the current drive velocity of the module in meters per second. */
  public double getVelocityMetersPerSec() {
    return inputs.driveVelocityRadPerSec * WHEEL_RADIUS_METERS;
  }

  /** Returns the module position (turn angle and drive position). */
  public SwerveModulePosition getPosition() {
    return new SwerveModulePosition(getPositionMeters(), getAngle());
  }

  /** Returns the module velocity (turn angle and drive velocity). */
  public SwerveModuleVelocity getVelocity() {
    return new SwerveModuleVelocity(getVelocityMetersPerSec(), getAngle());
  }

  /** Returns the module positions received this cycle. */
  public SwerveModulePosition[] getOdometryPositions() {
    return odometryPositions;
  }

  /** Returns the timestamps of the samples received this cycle. */
  public double[] getOdometryTimestamps() {
    return inputs.odometryTimestamps;
  }

  /** Returns the module position in radians. */
  public double getWheelRadiusCharacterizationPosition() {
    return inputs.drivePositionRad;
  }

  /** Returns the module velocity in rad/sec. */
  public double getFFCharacterizationVelocity() {
    return inputs.driveVelocityRadPerSec;
  }
}
