// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.subsystems.drive;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;
import org.wpilib.math.geometry.Rotation2d;

@GenerateBlank
public interface ModuleIO {
  @AutoLog
  public static class ModuleIOInputs {
    public boolean driveConnected = false;
    public double drivePositionRad = 0.0;
    public double driveVelocityRadPerSec = 0.0;
    public double driveAppliedVolts = 0.0;
    public double driveCurrentAmps = 0.0;

    public boolean turnConnected = false;
    public Rotation2d turnPosition = Rotation2d.ZERO;
    public double turnVelocityRadPerSec = 0.0;
    public double turnAppliedVolts = 0.0;
    public double turnCurrentAmps = 0.0;

    /** What the absolute encoder reads, from 0 to 1, before the offset. Used for setup. */
    public double turnAbsoluteEncoderRotations = 0.0;

    /**
     * How far the steering motor has turned the module since the code started, using the encoder
     * inside the motor. Used to catch a bad absolute encoder.
     */
    public double turnMotorPositionRad = 0.0;

    public double[] odometryTimestamps = new double[] {};
    public double[] odometryDrivePositionsRad = new double[] {};
    public Rotation2d[] odometryTurnPositions = new Rotation2d[] {};
  }

  /** Updates the set of loggable inputs. */
  public void updateInputs(ModuleIOInputs inputs);

  /** Run the drive motor at the specified open loop value. */
  public void setDriveOpenLoop(double output);

  /** Run the turn motor at the specified open loop value. */
  public void setTurnOpenLoop(double output);

  /** Run the drive motor at the specified velocity. */
  public void setDriveVelocity(double velocityRadPerSec);

  /** Run the turn motor to the specified rotation. */
  public void setTurnPosition(Rotation2d rotation);
}
