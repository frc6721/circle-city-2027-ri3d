package first.robot.subsystems.elevator;

import com.revrobotics.PersistMode;
import com.revrobotics.RelativeEncoder;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
import com.revrobotics.spark.config.SparkMaxConfig;
import first.robot.CanIds;
import first.robot.subsystems.elevator.ElevatorConstants.Motor;
import first.robot.subsystems.elevator.ElevatorConstants.Physical;
import first.robot.util.SparkUtil;

/**
 * The real elevator: one brushless motor on a SPARK MAX.
 *
 * <p><b>The elevator must be all the way down when the robot turns on.</b> The motor only knows how
 * far it has moved since then. If it starts anywhere else, every height is wrong and the soft
 * limits below won't protect it.
 */
public class ElevatorIOSpark implements ElevatorIO {
  private final SparkMax spark =
      new SparkMax(CanIds.MECHANISM_BUS, CanIds.ELEVATOR, MotorType.kBrushless);
  private final RelativeEncoder encoder = spark.getEncoder();

  public ElevatorIOSpark() {
    SparkMaxConfig config = new SparkMaxConfig();
    config
        .inverted(Motor.INVERTED)
        .idleMode(IdleMode.kBrake)
        .smartCurrentLimit(Motor.CURRENT_LIMIT_AMPS)
        .voltageCompensation(12.0);

    // The SPARK MAX stops the motor at these heights, even if our code has a mistake in it
    config
        .softLimit
        .forwardSoftLimit(Physical.MAX_HEIGHT_METERS / Physical.METERS_PER_MOTOR_TURN)
        .forwardSoftLimitEnabled(true)
        .reverseSoftLimit(Physical.MIN_HEIGHT_METERS / Physical.METERS_PER_MOTOR_TURN)
        .reverseSoftLimitEnabled(true);

    SparkUtil.tryUntilOk(
        5,
        () ->
            spark.configure(
                config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters));
    SparkUtil.setStartingPosition(
        spark, encoder, Physical.MIN_HEIGHT_METERS / Physical.METERS_PER_MOTOR_TURN);
  }

  @Override
  public void updateInputs(ElevatorIOInputs inputs) {
    var position = encoder.getPosition();
    var velocity = encoder.getVelocity();
    var output = spark.getAppliedOutput();
    var busVoltage = spark.getBusVoltage();
    var current = spark.getOutputCurrent();

    inputs.connected =
        position.isValid()
            && velocity.isValid()
            && output.isValid()
            && busVoltage.isValid()
            && current.isValid();
    inputs.positionKnown = !SparkUtil.hasLostPower(spark);
    inputs.heightMeters = position.get() * Physical.METERS_PER_MOTOR_TURN;
    inputs.velocityMetersPerSec = velocity.get() / 60.0 * Physical.METERS_PER_MOTOR_TURN;
    inputs.appliedVolts = output.get() * busVoltage.get();
    inputs.currentAmps = current.get();
  }

  @Override
  public void setVoltage(double volts) {
    spark.setVoltage(volts);
  }
}
