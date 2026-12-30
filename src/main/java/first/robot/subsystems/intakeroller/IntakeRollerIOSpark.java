package first.robot.subsystems.intakeroller;

import com.revrobotics.PersistMode;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
import com.revrobotics.spark.config.SparkMaxConfig;
import first.robot.CanIds;
import first.robot.subsystems.intakeroller.IntakeRollerConstants.Motor;
import first.robot.subsystems.intakeroller.IntakeRollerConstants.Physical;
import first.robot.util.SparkUtil;

/**
 * The real intake roller: two brushless motors on SPARK MAX controllers, turning the same rollers.
 */
public class IntakeRollerIOSpark implements IntakeRollerIO {
  private final SparkMax motorOne =
      new SparkMax(CanIds.MECHANISM_BUS, CanIds.INTAKE_ROLLER_ONE, MotorType.kBrushless);
  private final SparkMax motorTwo =
      new SparkMax(CanIds.MECHANISM_BUS, CanIds.INTAKE_ROLLER_TWO, MotorType.kBrushless);

  public IntakeRollerIOSpark() {
    configure(motorOne, Motor.ONE_INVERTED);
    configure(motorTwo, Motor.TWO_INVERTED);
  }

  private static void configure(SparkMax spark, boolean inverted) {
    SparkMaxConfig config = new SparkMaxConfig();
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
  public void updateInputs(IntakeRollerIOInputs inputs) {
    var motorOneVelocity = motorOne.getEncoder().getVelocity();
    var motorTwoVelocity = motorTwo.getEncoder().getVelocity();
    var motorOneCurrent = motorOne.getOutputCurrent();
    var motorTwoCurrent = motorTwo.getOutputCurrent();
    var output = motorOne.getAppliedOutput();
    var busVoltage = motorOne.getBusVoltage();

    inputs.connected =
        motorOneVelocity.isValid()
            && motorTwoVelocity.isValid()
            && motorOneCurrent.isValid()
            && motorTwoCurrent.isValid()
            && output.isValid()
            && busVoltage.isValid();
    // The motors turn together, so if one stops answering we can use the other one's speed
    var velocity = motorOneVelocity.isValid() ? motorOneVelocity : motorTwoVelocity;
    inputs.velocityRpm = velocity.get() / Physical.GEAR_RATIO;
    inputs.appliedVolts = output.get() * busVoltage.get();
    inputs.currentAmps = motorOneCurrent.get() + motorTwoCurrent.get();
  }

  @Override
  public void setVoltage(double volts) {
    motorOne.setVoltage(volts);
    motorTwo.setVoltage(volts);
  }
}
