package first.robot.subsystems.elevator;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;

/** What the elevator can sense and do. See RollerIO for how this pattern works. */
@GenerateBlank
public interface ElevatorIO {
  @AutoLog
  public static class ElevatorIOInputs {
    public boolean connected = false;

    /** False when the motor controller lost power and forgot where the elevator is. */
    public boolean positionKnown = false;

    public double heightMeters = 0.0;
    public double velocityMetersPerSec = 0.0;
    public double appliedVolts = 0.0;
    public double currentAmps = 0.0;
  }

  /** Reads every sensor. Called once per loop. */
  public void updateInputs(ElevatorIOInputs inputs);

  /** Sends a voltage to the motor, from -12 to 12. Positive is up. */
  public void setVoltage(double volts);
}
