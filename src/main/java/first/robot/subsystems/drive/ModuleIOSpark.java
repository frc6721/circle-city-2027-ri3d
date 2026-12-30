// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.subsystems.drive;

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
import org.wpilib.driverstation.RobotState;
import org.wpilib.hardware.rotation.AnalogEncoder;
import org.wpilib.math.filter.Debouncer;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.util.MathUtil;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.system.Timer;

/**
 * One real swerve module: a NEO (drive) and a Pulsar 775 (steering), each on a SPARK MAX, and a
 * Thrifty Absolute Encoder plugged into a Systemcore analog port.
 *
 * <p>The Thrifty encoder always knows which way the wheel points, but the SPARK MAX can't see it.
 * The motor's built-in encoder is plugged into the SPARK MAX, but it forgets its angle when the
 * power goes off. So we copy the angle from the Thrifty encoder into the motor's encoder. This is
 * called "seeding".
 */
public class ModuleIOSpark implements ModuleIO {
  /** The two encoders should always agree at least this well when the wheel is not turning. */
  private static final double MAX_DISAGREEMENT_DEGREES = 3.0;

  private final Rotation2d encoderOffset;

  // Hardware
  private final SparkMax driveSpark;
  private final SparkMax turnSpark;
  private final RelativeEncoder driveEncoder;
  private final RelativeEncoder turnEncoder;
  private final AnalogEncoder absoluteEncoder;
  private final SparkClosedLoopController driveController;
  private final SparkClosedLoopController turnController;
  private final Timer seedTimer = new Timer();
  private final Timer startupTimer = new Timer();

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
    turnEncoder = turnSpark.getEncoder();
    absoluteEncoder = new AnalogEncoder(corner.encoderPort());
    absoluteEncoder.setInverted(Motor.TURN_ENCODER_INVERTED);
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

    // Configure turn motor. The SPARK MAX works in motor turns, so one full turn of the module
    // is TURN_GEAR_RATIO motor turns.
    var turnConfig = new SparkMaxConfig();
    turnConfig
        .inverted(Motor.TURN_INVERTED)
        .idleMode(IdleMode.kBrake)
        .smartCurrentLimit(Motor.TURN_CURRENT_LIMIT_AMPS)
        .voltageCompensation(12.0);
    turnConfig
        .closedLoop
        .feedbackSensor(FeedbackSensor.kPrimaryEncoder)
        .positionWrappingEnabled(true)
        .positionWrappingInputRange(0.0, Physical.TURN_GEAR_RATIO)
        .pid(activeGains[2], 0.0, activeGains[3]);
    turnConfig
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
            turnSpark.configure(
                turnConfig, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters));
    SparkUtil.tryUntilOk(5, () -> turnEncoder.setPosition(getSeedPosition()));
    SparkUtil.tryUntilOk(5, turnSpark::clearFaults);
    seedTimer.start();
    startupTimer.start();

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
    inputs.turnPosition = motorTurnsToModuleAngle(turnPosition.get());
    inputs.turnVelocityRadPerSec =
        UnitConversions.rotationsPerMinuteToRadiansPerSecond(turnVelocity.get())
            / Physical.TURN_GEAR_RATIO;
    inputs.turnAppliedVolts = turnAppliedOutput.get() * turnBusVoltage.get();
    inputs.turnCurrentAmps = turnCurrentAmps.get();
    inputs.turnAbsoluteEncoderRotations = absoluteEncoder.get();

    // Update odometry inputs
    inputs.odometryTimestamps =
        timestampQueue.stream().mapToDouble((Double value) -> value).toArray();
    inputs.odometryDrivePositionsRad =
        drivePositionQueue.stream()
            .mapToDouble((Double value) ->
                UnitConversions.rotationsToRadians(value) / Physical.DRIVE_GEAR_RATIO)
            .toArray();
    inputs.odometryTurnPositions =
        turnPositionQueue.stream()
            .map(ModuleIOSpark::motorTurnsToModuleAngle)
            .toArray(Rotation2d[]::new);
    timestampQueue.clear();
    drivePositionQueue.clear();
    turnPositionQueue.clear();

    seedAgainIfNeeded(inputs);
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
    double setpoint =
        MathUtil.inputModulus(rotation.getRotations(), 0.0, 1.0) * Physical.TURN_GEAR_RATIO;
    turnController.setSetpoint(setpoint, ControlType.kPosition);
  }

  private static Rotation2d motorTurnsToModuleAngle(double motorTurns) {
    return Rotation2d.fromRotations(motorTurns / Physical.TURN_GEAR_RATIO);
  }

  /** Which way the wheel really points, from the Thrifty encoder. */
  private Rotation2d getAbsoluteAngle() {
    return Rotation2d.fromRotations(absoluteEncoder.get()).minus(encoderOffset);
  }

  /** What the motor's encoder should read right now, in motor turns. */
  private double getSeedPosition() {
    return getAbsoluteAngle().getRotations() * Physical.TURN_GEAR_RATIO;
  }

  /**
   * Copies the angle again if the SPARK MAX lost power and forgot it, and for the first few seconds
   * after startup in case the first reading was bad.
   *
   * <p>At any other time we trust the motor's encoder. If the two disagree then, the likely cause
   * is a loose Thrifty encoder wire, and copying a bad angle would break a wheel that was working.
   */
  private void seedAgainIfNeeded(ModuleIOInputs inputs) {
    double disagreement = Math.abs(getAbsoluteAngle().minus(inputs.turnPosition).getDegrees());
    inputs.turnEncodersAgree = disagreement < MAX_DISAGREEMENT_DEGREES;

    boolean lostPower = SparkUtil.hasLostPower(turnSpark);
    boolean justStarted = RobotState.isDisabled() && !startupTimer.hasElapsed(5.0);
    if (inputs.turnConnected && (lostPower || justStarted) && seedTimer.hasElapsed(1.0)) {
      if (!inputs.turnEncodersAgree) {
        turnEncoder.setPosition(getSeedPosition());
      }
      if (lostPower) {
        turnSpark.clearFaults();
      }
      seedTimer.restart();
    }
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
