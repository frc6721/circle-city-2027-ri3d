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
import org.wpilib.system.Timer;
import org.wpilib.util.Alert;

public class Module {
  // How we check that the two steering encoders agree
  private static final double SLOW_STEP_RAD = Math.toRadians(2.0); // in one loop
  private static final double MAX_SLOW_DISAGREEMENT_DEGREES = 15.0;
  private static final double MAX_DISAGREEMENT_DEGREES = 60.0;
  private static final double ENOUGH_MOVEMENT_RAD = Math.PI / 4.0;

  /** A wheel that moves this much farther than its speed allows must have restarted. */
  private static final double RESTART_JUMP_METERS = 0.25;

  private final ModuleIO io;
  private final ModuleIOInputsAutoLogged inputs = new ModuleIOInputsAutoLogged();
  private final int index;

  private final Alert driveDisconnectedAlert;
  private final Alert turnDisconnectedAlert;
  private final Alert encodersDisagreeAlert;
  private final Alert driveRestartedAlert;

  /** Where both steering encoders were the last time we compared them. */
  private Rotation2d comparedPosition = null;

  private double comparedMotorPositionRad = 0.0;
  private boolean comparedWhileSlow = false;
  private double lastTurnMotorPositionRad = 0.0;
  private Rotation2d lastTurnPosition = Rotation2d.ZERO;

  /** The biggest recent movement in one loop. It shrinks slowly after the wheel stops. */
  private double recentTurnStepRad = 0.0;

  // The last time the drive encoder changed: what it read, how fast it was going, and when
  private double lastEncoderMeters = 0.0;
  private double lastVelocityMetersPerSec = 0.0;
  private double lastChangeSeconds = 0.0;

  /** Distance from before the drive motor controller restarted. */
  private double restartOffsetMeters = 0.0;

  private double positionMeters = 0.0;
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
    driveRestartedAlert =
        new Alert(
            "The drive motor controller on module "
                + Integer.toString(index)
                + " lost power and restarted. Check its power wires and breaker.",
            Alert.Level.MEDIUM);
  }

  public void periodic() {
    io.updateInputs(inputs);
    Logger.processInputs("Drive/Module" + Integer.toString(index), inputs);

    // Calculate positions for odometry
    int sampleCount = inputs.odometryTimestamps.length; // All signals are sampled together
    odometryPositions = new SwerveModulePosition[sampleCount];
    for (int i = 0; i < sampleCount; i++) {
      double sampleMeters =
          removeRestarts(inputs.odometryDrivePositionsRad[i], inputs.odometryTimestamps[i]);
      Rotation2d angle = inputs.odometryTurnPositions[i];
      odometryPositions[i] = new SwerveModulePosition(sampleMeters, angle);
    }
    positionMeters = removeRestarts(inputs.drivePositionRad, Timer.getTimestamp());

    // Update alerts
    driveDisconnectedAlert.set(!inputs.driveConnected);
    turnDisconnectedAlert.set(!inputs.turnConnected);
    compareSteeringEncoders();
  }

  /**
   * Turns a drive encoder reading into meters driven.
   *
   * <p>A motor controller that loses power for a moment starts counting from 0 again. Without this,
   * the robot would think that the wheel suddenly rolled all the way back to where it started.
   */
  private double removeRestarts(double encoderRad, double timestampSeconds) {
    double encoderMeters = encoderRad * WHEEL_RADIUS_METERS;
    double velocity = getVelocityMetersPerSec();
    double moved = encoderMeters - lastEncoderMeters;
    if (moved != 0.0) {
      double seconds = Math.max(0.0, timestampSeconds - lastChangeSeconds);
      double expected = (velocity + lastVelocityMetersPerSec) / 2.0 * seconds;
      double fastest = Math.max(Math.abs(velocity), Math.abs(lastVelocityMetersPerSec));
      if (Math.abs(moved - expected) > RESTART_JUMP_METERS + fastest * seconds / 2.0) {
        restartOffsetMeters -= moved;
        driveRestartedAlert.set(true);
      }
      lastEncoderMeters = encoderMeters;
      lastVelocityMetersPerSec = velocity;
      lastChangeSeconds = timestampSeconds;
    }
    return encoderMeters + restartOffsetMeters;
  }

  /**
   * The encoder on the module and the one inside the motor should always turn the same amount. If
   * they don't, one of them has a bad wire or counts backward, and the wheel may never stop
   * turning.
   */
  private void compareSteeringEncoders() {
    double stepRad = Math.abs(inputs.turnMotorPositionRad - lastTurnMotorPositionRad);
    lastTurnMotorPositionRad = inputs.turnMotorPositionRad;
    double moduleStepRad = Math.abs(inputs.turnPosition.minus(lastTurnPosition).getRadians());
    lastTurnPosition = inputs.turnPosition;
    recentTurnStepRad = Math.max(Math.max(stepRad, moduleStepRad), 0.7 * recentTurnStepRad);
    // One reading can be older than the other, so they only match well when the wheel turns slowly
    boolean slow = recentTurnStepRad < SLOW_STEP_RAD;

    // One very big step means the motor controller just started, not that an encoder is bad
    if (!inputs.turnConnected || comparedPosition == null || stepRad > Math.PI) {
      startComparingFromHere(slow);
      return;
    }

    double motorMovedRad = inputs.turnMotorPositionRad - comparedMotorPositionRad;
    Rotation2d moduleMoved = inputs.turnPosition.minus(comparedPosition);
    double differenceDegrees =
        Math.abs(moduleMoved.minus(new Rotation2d(motorMovedRad)).getDegrees());
    boolean exact = slow && comparedWhileSlow;

    if (differenceDegrees > (exact ? MAX_SLOW_DISAGREEMENT_DEGREES : MAX_DISAGREEMENT_DEGREES)) {
      encodersDisagreeAlert.set(true);
      startComparingFromHere(slow);
    } else if (exact && Math.abs(motorMovedRad) > ENOUGH_MOVEMENT_RAD) {
      encodersDisagreeAlert.set(false);
      startComparingFromHere(true);
    } else if ((slow && !comparedWhileSlow) || Math.abs(motorMovedRad) > Math.PI) {
      startComparingFromHere(slow);
    }
  }

  private void startComparingFromHere(boolean slow) {
    comparedPosition = inputs.turnPosition;
    comparedMotorPositionRad = inputs.turnMotorPositionRad;
    comparedWhileSlow = slow;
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

  /** Sends a steady voltage to each motor. Only use this to check which way they turn. */
  public void runVolts(double driveVolts, double turnVolts) {
    io.setDriveOpenLoop(driveVolts);
    io.setTurnOpenLoop(turnVolts);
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
    return positionMeters;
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
