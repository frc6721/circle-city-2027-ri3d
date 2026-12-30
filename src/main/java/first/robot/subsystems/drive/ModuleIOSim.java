// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.subsystems.drive;

import first.robot.Constants;
import first.robot.subsystems.drive.DriveConstants.Corner;
import first.robot.subsystems.drive.DriveConstants.Gains;
import first.robot.subsystems.drive.DriveConstants.Physical;
import org.wpilib.math.controller.PIDController;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.system.Models;
import org.wpilib.math.util.MathUtil;
import org.wpilib.simulation.DCMotorSim;
import org.wpilib.system.Timer;

/** Physics sim implementation of module IO. */
public class ModuleIOSim implements ModuleIO {
  private final DCMotorSim driveSim;
  private final DCMotorSim turnSim;
  private final Rotation2d encoderOffset;

  private boolean driveClosedLoop = false;
  private boolean turnClosedLoop = false;
  private PIDController driveController = new PIDController(0.0, 0.0, 0.0);
  private PIDController turnController = new PIDController(0.0, 0.0, 0.0);
  private double driveFFVolts = 0.0;
  private double driveAppliedVolts = 0.0;
  private double turnAppliedVolts = 0.0;

  public ModuleIOSim(Corner corner) {
    encoderOffset = corner.encoderOffset();

    // Create drive and turn sim models
    driveSim =
        new DCMotorSim(
            Models.angularPositionFromPhysicalConstants(
                Physical.DRIVE_MOTOR, Physical.DRIVE_MOI_KG_M2, Physical.DRIVE_GEAR_RATIO),
            Physical.DRIVE_MOTOR);
    turnSim =
        new DCMotorSim(
            Models.angularPositionFromPhysicalConstants(
                Physical.TURN_MOTOR, Physical.TURN_MOI_KG_M2, Physical.TURN_GEAR_RATIO),
            Physical.TURN_MOTOR);

    // Enable wrapping for turn PID
    turnController.enableContinuousInput(-Math.PI, Math.PI);
  }

  @Override
  public void updateInputs(ModuleIOInputs inputs) {
    // Use the latest tuning numbers
    driveController.setPID(Gains.DRIVE_KP.get(), 0.0, Gains.DRIVE_KD.get());
    turnController.setPID(Gains.TURN_KP.get(), 0.0, Gains.TURN_KD.get());

    // Run closed-loop control
    if (driveClosedLoop) {
      driveAppliedVolts = driveFFVolts + driveController.calculate(driveSim.getAngularVelocity());
    } else {
      driveController.reset();
    }
    if (turnClosedLoop) {
      turnAppliedVolts = turnController.calculate(turnSim.getAngularPosition());
    } else {
      turnController.reset();
    }

    // Update simulation state
    driveSim.setInputVoltage(Math.clamp(driveAppliedVolts, -12.0, 12.0));
    turnSim.setInputVoltage(Math.clamp(turnAppliedVolts, -12.0, 12.0));
    driveSim.update(Constants.loopPeriodSecs);
    turnSim.update(Constants.loopPeriodSecs);

    // Update drive inputs
    inputs.driveConnected = true;
    inputs.drivePositionRad = driveSim.getAngularPosition();
    inputs.driveVelocityRadPerSec = driveSim.getAngularVelocity();
    inputs.driveAppliedVolts = driveAppliedVolts;
    inputs.driveCurrentAmps = Math.abs(driveSim.getMotorCurrent());

    // Update turn inputs
    inputs.turnConnected = true;
    inputs.turnPosition = new Rotation2d(turnSim.getAngularPosition());
    inputs.turnVelocityRadPerSec = turnSim.getAngularVelocity();
    inputs.turnAppliedVolts = turnAppliedVolts;
    inputs.turnCurrentAmps = Math.abs(turnSim.getMotorCurrent());
    inputs.turnAbsoluteEncoderRotations =
        MathUtil.inputModulus(inputs.turnPosition.plus(encoderOffset).getRotations(), 0.0, 1.0);
    inputs.turnMotorPositionRad = turnSim.getAngularPosition();

    // Update odometry inputs
    inputs.odometryTimestamps = new double[] {Timer.getMonotonicTimestamp()};
    inputs.odometryDrivePositionsRad = new double[] {inputs.drivePositionRad};
    inputs.odometryTurnPositions = new Rotation2d[] {inputs.turnPosition};
  }

  @Override
  public void setDriveOpenLoop(double output) {
    driveClosedLoop = false;
    driveAppliedVolts = output;
  }

  @Override
  public void setTurnOpenLoop(double output) {
    turnClosedLoop = false;
    turnAppliedVolts = output;
  }

  @Override
  public void setDriveVelocity(double velocityRadPerSec) {
    driveClosedLoop = true;
    driveFFVolts =
        Gains.DRIVE_KS.get() * Math.signum(velocityRadPerSec)
            + Gains.DRIVE_KV.get() * velocityRadPerSec;
    driveController.setSetpoint(velocityRadPerSec);
  }

  @Override
  public void setTurnPosition(Rotation2d rotation) {
    turnClosedLoop = true;
    turnController.setSetpoint(rotation.getRadians());
  }
}
