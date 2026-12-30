// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.subsystems.drive;

import com.revrobotics.AbsoluteEncoder;
import com.revrobotics.PersistMode;
import com.revrobotics.RelativeEncoder;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.ClosedLoopSlot;
import com.revrobotics.spark.FeedbackSensor;
import com.revrobotics.spark.SparkClosedLoopController;
import com.revrobotics.spark.SparkClosedLoopController.ArbFFUnits;
import com.revrobotics.spark.SparkLowLevel.ControlType;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
import com.revrobotics.spark.config.SparkMaxConfig;
import first.robot.CanIds;
import first.robot.Constants;
import first.robot.subsystems.drive.DriveConstants.Corner;
import first.robot.subsystems.drive.DriveConstants.Gains;
import first.robot.subsystems.drive.DriveConstants.Motor;
import first.robot.subsystems.drive.DriveConstants.Physical;
import first.robot.util.SparkUtil;
import java.util.Arrays;
import java.util.Queue;
import org.wpilib.math.filter.Debouncer;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.util.MathUtil;
import org.wpilib.math.util.UnitConversions;

/**
 * One real SDS MK4i swerve module: a NEO that drives and a NEO that steers, each on a SPARK MAX.
 *
 * <p>The module's encoder is plugged into the steering SPARK MAX's data port. It is "absolute",
 * which means it still knows which way the wheel points after the power goes off. The SPARK MAX
 * steers with it directly.
 */
public class ModuleIOSpark implements ModuleIO {
  private final Rotation2d encoderOffset;

  // Hardware
  private final SparkMax driveSpark;
  private final SparkMax turnSpark;
  private final RelativeEncoder driveEncoder;
  private final AbsoluteEncoder turnEncoder;

  /** The encoder inside the steering motor. We only use it to check the other one. */
  private final RelativeEncoder turnMotorEncoder;

  private final SparkClosedLoopController driveController;
  private final SparkClosedLoopController turnController;

  /** The PID gains the SPARK MAXes are using now: drive P, drive D, turn P, turn D. */
  private double[] activeGains = latestGains();

  // Extra readings taken between loops, used to track the robot's position
  private final Queue<Double> timestampQueue;
  private final Queue<Double> drivePositionQueue;
  private final Queue<Double> turnPositionQueue;

  // Only report a motor as disconnected after half a second, to ignore short glitches
  private final Debouncer driveConnectedDebounce =
      new Debouncer(0.5, Debouncer.DebounceType.FALLING);
  private final Debouncer turnConnectedDebounce =
      new Debouncer(0.5, Debouncer.DebounceType.FALLING);

  public ModuleIOSpark(Corner corner) {
    encoderOffset = corner.encoderOffset();
    driveSpark = new SparkMax(CanIds.DRIVE_BUS, corner.driveCanId(), MotorType.kBrushless);
    turnSpark = new SparkMax(CanIds.DRIVE_BUS, corner.turnCanId(), MotorType.kBrushless);
    driveEncoder = driveSpark.getEncoder();
    turnEncoder = turnSpark.getAbsoluteEncoder();
    turnMotorEncoder = turnSpark.getEncoder();
    driveController = driveSpark.getClosedLoopController();
    turnController = turnSpark.getClosedLoopController();

    int loopPeriodMs = (int) UnitConversions.secondsToMilliseconds(Constants.loopPeriodSecs);
    int odometryPeriodMs = (int) (1000.0 / Motor.ODOMETRY_FREQUENCY_HZ);

    // Configure drive motor
    var driveConfig = new SparkMaxConfig();
    driveConfig
        .idleMode(IdleMode.kBrake)
        .smartCurrentLimit(Motor.DRIVE_CURRENT_LIMIT_AMPS)
        .voltageCompensation(12.0);
    driveConfig
        .closedLoop
        .feedbackSensor(FeedbackSensor.kPrimaryEncoder)
        .pid(activeGains[0], 0.0, activeGains[1]);
    driveConfig
        .signals
        .primaryEncoderPositionAlwaysOn(true)
        .primaryEncoderPositionPeriodMs(odometryPeriodMs)
        .primaryEncoderVelocityAlwaysOn(true)
        .primaryEncoderVelocityPeriodMs(loopPeriodMs)
        .appliedOutputPeriodMs(loopPeriodMs)
        .busVoltagePeriodMs(loopPeriodMs)
        .outputCurrentPeriodMs(loopPeriodMs);
    SparkUtil.tryUntilOk(
        5,
        () ->
            driveSpark.configure(
                driveConfig, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters));
    SparkUtil.tryUntilOk(5, () -> driveEncoder.setPosition(0.0));

    // Configure turn motor. The module's encoder reads from 0 to 1, and 1 is one full turn.
    var turnConfig = new SparkMaxConfig();
    turnConfig
        .inverted(Motor.TURN_INVERTED)
        .idleMode(IdleMode.kBrake)
        .smartCurrentLimit(Motor.TURN_CURRENT_LIMIT_AMPS)
        .voltageCompensation(12.0);
    turnConfig.absoluteEncoder.inverted(Motor.TURN_ENCODER_INVERTED).averageDepth(2);
    turnConfig
        .closedLoop
        .feedbackSensor(FeedbackSensor.kAbsoluteEncoder)
        .positionWrappingEnabled(true)
        .positionWrappingInputRange(0.0, 1.0)
        .pid(activeGains[2], 0.0, activeGains[3]);
    turnConfig
        .signals
        .absoluteEncoderPositionAlwaysOn(true)
        .absoluteEncoderPositionPeriodMs(odometryPeriodMs)
        .absoluteEncoderVelocityAlwaysOn(true)
        .absoluteEncoderVelocityPeriodMs(loopPeriodMs)
        .primaryEncoderPositionPeriodMs(loopPeriodMs)
        .appliedOutputPeriodMs(loopPeriodMs)
        .busVoltagePeriodMs(loopPeriodMs)
        .outputCurrentPeriodMs(loopPeriodMs);
    SparkUtil.tryUntilOk(
        5,
        () ->
            turnSpark.configure(
                turnConfig, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters));

    // Create odometry queues
    timestampQueue = SparkOdometryThread.getInstance().makeTimestampQueue();
    drivePositionQueue =
        SparkOdometryThread.getInstance().registerSparkSignal(driveEncoder::getPosition);
    turnPositionQueue =
        SparkOdometryThread.getInstance().registerSparkSignal(turnEncoder::getPosition);
  }

  @Override
  public void updateInputs(ModuleIOInputs inputs) {
    updateGains();

    // Update drive inputs
    var drivePosition = driveEncoder.getPosition();
    var driveVelocity = driveEncoder.getVelocity();
    var driveAppliedOutput = driveSpark.getAppliedOutput();
    var driveBusVoltage = driveSpark.getBusVoltage();
    var driveCurrentAmps = driveSpark.getOutputCurrent();

    inputs.driveConnected =
        driveConnectedDebounce.calculate(
            drivePosition.isValid()
                && driveVelocity.isValid()
                && driveAppliedOutput.isValid()
                && driveBusVoltage.isValid()
                && driveCurrentAmps.isValid());
    inputs.drivePositionRad =
        UnitConversions.rotationsToRadians(drivePosition.get()) / Physical.DRIVE_GEAR_RATIO;
    inputs.driveVelocityRadPerSec =
        UnitConversions.rotationsPerMinuteToRadiansPerSecond(driveVelocity.get())
            / Physical.DRIVE_GEAR_RATIO;
    inputs.driveAppliedVolts = driveAppliedOutput.get() * driveBusVoltage.get();
    inputs.driveCurrentAmps = driveCurrentAmps.get();

    // Update turn inputs
    var turnPosition = turnEncoder.getPosition();
    var turnVelocity = turnEncoder.getVelocity();
    var turnAppliedOutput = turnSpark.getAppliedOutput();
    var turnBusVoltage = turnSpark.getBusVoltage();
    var turnCurrentAmps = turnSpark.getOutputCurrent();

    inputs.turnConnected =
        turnConnectedDebounce.calculate(
            turnPosition.isValid()
                && turnVelocity.isValid()
                && turnAppliedOutput.isValid()
                && turnBusVoltage.isValid()
                && turnCurrentAmps.isValid());
    inputs.turnPosition = getModuleAngle(turnPosition.get());
    inputs.turnVelocityRadPerSec =
        UnitConversions.rotationsPerMinuteToRadiansPerSecond(turnVelocity.get());
    inputs.turnAppliedVolts = turnAppliedOutput.get() * turnBusVoltage.get();
    inputs.turnCurrentAmps = turnCurrentAmps.get();
    inputs.turnAbsoluteEncoderRotations = turnPosition.get();
    inputs.turnMotorPositionRad =
        UnitConversions.rotationsToRadians(turnMotorEncoder.getPosition().get())
            / Physical.TURN_GEAR_RATIO;

    // Update odometry inputs
    inputs.odometryTimestamps =
        timestampQueue.stream().mapToDouble((Double value) -> value).toArray();
    inputs.odometryDrivePositionsRad =
        drivePositionQueue.stream()
            .mapToDouble((Double value) ->
                UnitConversions.rotationsToRadians(value) / Physical.DRIVE_GEAR_RATIO)
            .toArray();
    inputs.odometryTurnPositions =
        turnPositionQueue.stream().map(this::getModuleAngle).toArray(Rotation2d[]::new);
    timestampQueue.clear();
    drivePositionQueue.clear();
    turnPositionQueue.clear();
  }

  @Override
  public void setDriveOpenLoop(double output) {
    driveSpark.setVoltage(output);
  }

  @Override
  public void setTurnOpenLoop(double output) {
    turnSpark.setVoltage(output);
  }

  @Override
  public void setDriveVelocity(double velocityRadPerSec) {
    double ffVolts =
        Gains.DRIVE_KS.get() * Math.signum(velocityRadPerSec)
            + Gains.DRIVE_KV.get() * velocityRadPerSec;
    driveController.setSetpoint(
        UnitConversions.radiansPerSecondToRotationsPerMinute(
            velocityRadPerSec * Physical.DRIVE_GEAR_RATIO),
        ControlType.kVelocity,
        ClosedLoopSlot.kSlot0,
        ffVolts,
        ArbFFUnits.kVoltage);
  }

  @Override
  public void setTurnPosition(Rotation2d rotation) {
    double setpoint = MathUtil.inputModulus(rotation.plus(encoderOffset).getRotations(), 0.0, 1.0);
    turnController.setSetpoint(setpoint, ControlType.kPosition);
  }

  /** Turns what the encoder reads into which way the wheel points. */
  private Rotation2d getModuleAngle(double encoderRotations) {
    return Rotation2d.fromRotations(encoderRotations).minus(encoderOffset);
  }

  private static double[] latestGains() {
    return new double[] {
      Gains.DRIVE_KP.get(), Gains.DRIVE_KD.get(), Gains.TURN_KP.get(), Gains.TURN_KD.get()
    };
  }

  /** Sends new PID gains to the SPARK MAXes, but only when someone has changed one. */
  private void updateGains() {
    double[] latest = latestGains();
    if (Arrays.equals(latest, activeGains)) {
      return;
    }
    activeGains = latest;

    var driveConfig = new SparkMaxConfig();
    driveConfig.closedLoop.pid(latest[0], 0.0, latest[1]);
    driveSpark.configureAsync(
        driveConfig, ResetMode.kNoResetSafeParameters, PersistMode.kNoPersistParameters);

    var turnConfig = new SparkMaxConfig();
    turnConfig.closedLoop.pid(latest[2], 0.0, latest[3]);
    turnSpark.configureAsync(
        turnConfig, ResetMode.kNoResetSafeParameters, PersistMode.kNoPersistParameters);
  }
}
