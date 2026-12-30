package first.robot.subsystems.flywheel;

import com.revrobotics.PersistMode;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.SparkFlex;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
import com.revrobotics.spark.config.SparkFlexConfig;
import first.robot.CanIds;
import first.robot.subsystems.flywheel.FlywheelConstants.Motor;
import first.robot.subsystems.flywheel.FlywheelConstants.Physical;
import first.robot.util.SparkUtil;

/** The real flywheel: two brushless motors on SPARK Flex controllers, turning the same wheels. */
public class FlywheelIOSpark implements FlywheelIO {
  private final SparkFlex left =
      new SparkFlex(CanIds.MECHANISM_BUS, CanIds.FLYWHEEL_LEFT, MotorType.kBrushless);
  private final SparkFlex right =
      new SparkFlex(CanIds.MECHANISM_BUS, CanIds.FLYWHEEL_RIGHT, MotorType.kBrushless);

  public FlywheelIOSpark() {
    configure(left, Motor.LEFT_INVERTED);
    configure(right, Motor.RIGHT_INVERTED);
  }

  private static void configure(SparkFlex spark, boolean inverted) {
    SparkFlexConfig config = new SparkFlexConfig();
    config
        .secondaryCurrentLimit(Motor.INSTANT_CURRENT_LIMIT_AMPS)
        .inverted(inverted)
        .idleMode(IdleMode.kCoast)
        .smartCurrentLimit(Motor.CURRENT_LIMIT_AMPS)
        .voltageCompensation(12.0);
    SparkUtil.tryUntilOk(
        5,
        () ->
            spark.configure(
                config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters));
  }

  @Override
  public void updateInputs(FlywheelIOInputs inputs) {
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
