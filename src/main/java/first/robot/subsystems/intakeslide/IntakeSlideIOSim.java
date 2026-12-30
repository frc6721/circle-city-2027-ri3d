package first.robot.subsystems.intakeslide;

import first.robot.Constants;
import first.robot.subsystems.intakeslide.IntakeSlideConstants.Physical;
import org.wpilib.simulation.ElevatorSim;

/**
 * A pretend intake slide that follows real physics, so you can test code without a robot.
 *
 * <p>WPILib has no slide simulation, so this is an elevator with gravity turned off.
 */
public class IntakeSlideIOSim implements IntakeSlideIO {
  private final ElevatorSim sim =
      new ElevatorSim(
          Physical.MOTOR,
          Physical.GEAR_RATIO,
          Physical.CARRIAGE_MASS_KG,
          Physical.PINION_RADIUS_METERS,
          Physical.MIN_EXTENSION_METERS,
          Physical.MAX_EXTENSION_METERS,
          false, // a level slide has no gravity pulling it back
          Physical.MIN_EXTENSION_METERS); // starting extension
  private double appliedVolts = 0.0;

  @Override
  public void updateInputs(IntakeSlideIOInputs inputs) {
    sim.setInputVoltage(appliedVolts);
    sim.update(Constants.loopPeriodSecs);

    inputs.connected = true;
    inputs.positionKnown = true;
    inputs.extensionMeters = sim.getPosition();
    inputs.velocityMetersPerSec = sim.getVelocity();
    inputs.appliedVolts = appliedVolts;
    inputs.currentAmps = Math.abs(sim.getMotorCurrent());
  }

  @Override
  public void setVoltage(double volts) {
    appliedVolts = Math.clamp(volts, -12.0, 12.0);
  }
}
