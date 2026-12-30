package first.robot.subsystems.flywheel;

import first.robot.Constants;
import first.robot.subsystems.flywheel.FlywheelConstants.Physical;
import org.wpilib.math.system.Models;
import org.wpilib.math.util.UnitConversions;
import org.wpilib.simulation.FlywheelSim;

/** A pretend flywheel that follows real physics, so you can test code without a robot. */
public class FlywheelIOSim implements FlywheelIO {
  private final FlywheelSim sim =
      new FlywheelSim(
          Models.angularVelocityFromPhysicalConstants(
              Physical.MOTOR, Physical.MOI_KG_M2, Physical.GEAR_RATIO),
          Physical.MOTOR);
  private double appliedVolts = 0.0;

  @Override
  public void updateInputs(FlywheelIOInputs inputs) {
    sim.setInputVoltage(appliedVolts);
    sim.update(Constants.loopPeriodSecs);

    inputs.connected = true;
    inputs.velocityRpm =
        UnitConversions.radiansPerSecondToRotationsPerMinute(sim.getAngularVelocity());
    inputs.appliedVolts = appliedVolts;
    inputs.currentAmps = Math.abs(sim.getMotorCurrent());
  }

  @Override
  public void setVoltage(double volts) {
    // A real battery can't give more than about 12 volts
    appliedVolts = Math.clamp(volts, -12.0, 12.0);
  }
}
