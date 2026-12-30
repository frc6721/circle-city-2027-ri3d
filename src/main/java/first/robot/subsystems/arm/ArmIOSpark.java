package first.robot.subsystems.arm;

import com.revrobotics.PersistMode;
import com.revrobotics.RelativeEncoder;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
import com.revrobotics.spark.config.SparkMaxConfig;
import first.robot.CanIds;
import first.robot.subsystems.arm.ArmConstants.Motor;
import first.robot.subsystems.arm.ArmConstants.Physical;
import first.robot.util.SparkUtil;

/**
 * The real arm: one brushless motor on a SPARK MAX.
 *
 * <p><b>The arm must be at STARTING_ANGLE_DEGREES when the robot turns on.</b> The motor only knows
 * how far it has moved since then. If it starts anywhere else, every angle is wrong and the soft
 * limits below won't protect it.
 */
public class ArmIOSpark implements ArmIO {
  private final SparkMax spark =
      new SparkMax(CanIds.MECHANISM_BUS, CanIds.ARM, MotorType.kBrushless);
  private final RelativeEncoder encoder = spark.getEncoder();

  public ArmIOSpark() {
    SparkMaxConfig config = new SparkMaxConfig();
    config
        .inverted(Motor.INVERTED)
        .idleMode(IdleMode.kBrake)
        .smartCurrentLimit(Motor.CURRENT_LIMIT_AMPS)
        .voltageCompensation(12.0);

    // The SPARK MAX stops the motor at these angles, even if our code has a mistake in it
    config
        .softLimit
        .forwardSoftLimit(Physical.MAX_ANGLE_DEGREES / Physical.DEGREES_PER_MOTOR_TURN)
        .forwardSoftLimitEnabled(true)
        .reverseSoftLimit(Physical.MIN_ANGLE_DEGREES / Physical.DEGREES_PER_MOTOR_TURN)
        .reverseSoftLimitEnabled(true);

    SparkUtil.tryUntilOk(
        5,
        () ->
            spark.configure(
                config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters));
    SparkUtil.setStartingPosition(
        spark, encoder, Physical.STARTING_ANGLE_DEGREES / Physical.DEGREES_PER_MOTOR_TURN);
  }

  @Override
  public void updateInputs(ArmIOInputs inputs) {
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
    inputs.angleDegrees = position.get() * Physical.DEGREES_PER_MOTOR_TURN;
    inputs.velocityDegreesPerSec = velocity.get() / 60.0 * Physical.DEGREES_PER_MOTOR_TURN;
    inputs.appliedVolts = output.get() * busVoltage.get();
    inputs.currentAmps = current.get();
  }

  @Override
  public void setVoltage(double volts) {
    spark.setVoltage(volts);
  }
}
