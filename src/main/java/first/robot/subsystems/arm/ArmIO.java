package first.robot.subsystems.arm;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;

/** What the arm can sense and do. See RollerIO for how this pattern works. */
@GenerateBlank
public interface ArmIO {
  @AutoLog
  public static class ArmIOInputs {
    public boolean connected = false;

    /** False when the motor controller lost power and forgot where the arm is. */
    public boolean positionKnown = false;

    public double angleDegrees = 0.0;
    public double velocityDegreesPerSec = 0.0;
    public double appliedVolts = 0.0;
    public double currentAmps = 0.0;
  }

  /** Reads every sensor. Called once per loop. */
  public void updateInputs(ArmIOInputs inputs);

  /** Sends a voltage to the motor, from -12 to 12. Positive is up. */
  public void setVoltage(double volts);
}
