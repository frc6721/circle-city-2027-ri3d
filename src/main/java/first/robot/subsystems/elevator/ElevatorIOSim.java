package first.robot.subsystems.elevator;

import first.robot.Constants;
import first.robot.subsystems.elevator.ElevatorConstants.Physical;
import org.wpilib.simulation.ElevatorSim;

/** A pretend elevator that follows real physics, so you can test code without a robot. */
public class ElevatorIOSim implements ElevatorIO {
  private final ElevatorSim sim =
      new ElevatorSim(
          Physical.MOTOR,
          Physical.GEAR_RATIO,
          Physical.CARRIAGE_MASS_KG,
          Physical.DRUM_RADIUS_METERS,
          Physical.MIN_HEIGHT_METERS,
          Physical.MAX_HEIGHT_METERS,
          true, // simulate gravity
          Physical.MIN_HEIGHT_METERS); // starting height
  private double appliedVolts = 0.0;

  @Override
  public void updateInputs(ElevatorIOInputs inputs) {
    sim.setInputVoltage(appliedVolts);
    sim.update(Constants.loopPeriodSecs);

    inputs.connected = true;
    inputs.positionKnown = true;
    inputs.heightMeters = sim.getPosition();
    inputs.velocityMetersPerSec = sim.getVelocity();
    inputs.appliedVolts = appliedVolts;
    inputs.currentAmps = Math.abs(sim.getMotorCurrent());
  }

  @Override
  public void setVoltage(double volts) {
    appliedVolts = Math.clamp(volts, -12.0, 12.0);
  }
}
