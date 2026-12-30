package first.robot.subsystems.arm;

import first.robot.Constants;
import first.robot.subsystems.arm.ArmConstants.Physical;
import org.wpilib.simulation.SingleJointedArmSim;

/** A pretend arm that follows real physics, so you can test code without a robot. */
public class ArmIOSim implements ArmIO {
  private final SingleJointedArmSim sim =
      new SingleJointedArmSim(
          Physical.MOTOR,
          Physical.GEAR_RATIO,
          Physical.MOI_KG_M2,
          Physical.LENGTH_METERS,
          Math.toRadians(Physical.MIN_ANGLE_DEGREES),
          Math.toRadians(Physical.MAX_ANGLE_DEGREES),
          true, // simulate gravity
          Math.toRadians(Physical.STARTING_ANGLE_DEGREES));
  private double appliedVolts = 0.0;

  @Override
  public void updateInputs(ArmIOInputs inputs) {
    sim.setInputVoltage(appliedVolts);
    sim.update(Constants.loopPeriodSecs);

    inputs.connected = true;
    inputs.positionKnown = true;
    inputs.angleDegrees = Math.toDegrees(sim.getAngle());
    inputs.velocityDegreesPerSec = Math.toDegrees(sim.getVelocity());
    inputs.appliedVolts = appliedVolts;
    inputs.currentAmps = Math.abs(sim.getMotorCurrent());
  }

  @Override
  public void setVoltage(double volts) {
    appliedVolts = Math.clamp(volts, -12.0, 12.0);
  }
}
