package first.robot.subsystems.hopper;

import com.revrobotics.PersistMode;
import com.revrobotics.RelativeEncoder;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
import com.revrobotics.spark.config.SparkMaxConfig;
import first.robot.CanIds;
import first.robot.subsystems.hopper.HopperConstants.Motor;
import first.robot.subsystems.hopper.HopperConstants.Physical;
import first.robot.util.SparkUtil;

/** The real hopper: one brushless motor on a SPARK MAX. */
public class HopperIOSpark implements HopperIO {
  private final SparkMax spark =
      new SparkMax(CanIds.MECHANISM_BUS, CanIds.HOPPER, MotorType.kBrushless);
  private final RelativeEncoder encoder = spark.getEncoder();

  public HopperIOSpark() {
    SparkMaxConfig config = new SparkMaxConfig();
    config
        .secondaryCurrentLimit(Motor.INSTANT_CURRENT_LIMIT_AMPS)
        .inverted(Motor.INVERTED)
        .idleMode(IdleMode.kBrake) // stop quickly, so a ball does not roll into the flywheel
        .smartCurrentLimit(Motor.CURRENT_LIMIT_AMPS)
        .voltageCompensation(12.0);

    // Try a few times, because a setting can get lost if the CAN bus is busy at startup
    SparkUtil.tryUntilOk(
        5,
        () ->
            spark.configure(
                config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters));
  }

  @Override
  public void updateInputs(HopperIOInputs inputs) {
    var velocity = encoder.getVelocity();
    var output = spark.getAppliedOutput();
    var busVoltage = spark.getBusVoltage();
    var current = spark.getOutputCurrent();

    inputs.connected =
        velocity.isValid() && output.isValid() && busVoltage.isValid() && current.isValid();
    inputs.velocityRpm = velocity.get() / Physical.GEAR_RATIO;
    inputs.appliedVolts = output.get() * busVoltage.get();
    inputs.currentAmps = current.get();
  }

  @Override
  public void setVoltage(double volts) {
    spark.setVoltage(volts);
  }
}
