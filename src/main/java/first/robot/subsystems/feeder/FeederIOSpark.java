package first.robot.subsystems.feeder;

import com.revrobotics.PersistMode;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
import com.revrobotics.spark.config.SparkMaxConfig;
import first.robot.CanIds;
import first.robot.subsystems.feeder.FeederConstants.Motor;
import first.robot.subsystems.feeder.FeederConstants.Physical;
import first.robot.util.SparkUtil;

/** The real feeder: two brushless motors on SPARK MAX controllers, turning the same rollers. */
public class FeederIOSpark implements FeederIO {
  private final SparkMax left =
      new SparkMax(CanIds.MECHANISM_BUS, CanIds.FEEDER_LEFT, MotorType.kBrushless);
  private final SparkMax right =
      new SparkMax(CanIds.MECHANISM_BUS, CanIds.FEEDER_RIGHT, MotorType.kBrushless);

  public FeederIOSpark() {
    configure(left, Motor.LEFT_INVERTED);
    configure(right, Motor.RIGHT_INVERTED);
  }

  private static void configure(SparkMax spark, boolean inverted) {
    SparkMaxConfig config = new SparkMaxConfig();
    config
        .secondaryCurrentLimit(Motor.INSTANT_CURRENT_LIMIT_AMPS)
        .inverted(inverted)
        .idleMode(IdleMode.kBrake) // stop quickly, so a ball does not roll into the flywheel
        .smartCurrentLimit(Motor.CURRENT_LIMIT_AMPS)
        .voltageCompensation(12.0);
    SparkUtil.tryUntilOk(
        5,
        () ->
            spark.configure(
                config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters));
  }

  @Override
  public void updateInputs(FeederIOInputs inputs) {
    var leftVelocity = left.getEncoder().getVelocity();
    var rightVelocity = right.getEncoder().getVelocity();
    var leftCurrent = left.getOutputCurrent();
    var rightCurrent = right.getOutputCurrent();
    var output = left.getAppliedOutput();
    var busVoltage = left.getBusVoltage();

    inputs.connected =
        leftVelocity.isValid()
            && rightVelocity.isValid()
            && leftCurrent.isValid()
            && rightCurrent.isValid()
            && output.isValid()
            && busVoltage.isValid();
    // The motors turn together, so if one stops answering we can use the other one's speed
    var velocity = leftVelocity.isValid() ? leftVelocity : rightVelocity;
    inputs.velocityRpm = velocity.get() / Physical.GEAR_RATIO;
    inputs.appliedVolts = output.get() * busVoltage.get();
    inputs.currentAmps = leftCurrent.get() + rightCurrent.get();
  }

  @Override
  public void setVoltage(double volts) {
    left.setVoltage(volts);
    right.setVoltage(volts);
  }
}
