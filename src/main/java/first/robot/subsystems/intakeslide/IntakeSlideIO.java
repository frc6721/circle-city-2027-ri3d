package first.robot.subsystems.intakeslide;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;

/** What the intake can sense and do. See RollerIO for how this pattern works. */
@GenerateBlank
public interface IntakeSlideIO {
  @AutoLog
  public static class IntakeSlideIOInputs {
    public boolean connected = false;

    /** False when the motor controller lost power and forgot where the intake is. */
    public boolean positionKnown = false;

    public double extensionMeters = 0.0;
    public double velocityMetersPerSec = 0.0;
    public double appliedVolts = 0.0;
    public double currentAmps = 0.0;
  }

  /** Reads every sensor. Called once per loop. */
  public void updateInputs(IntakeSlideIOInputs inputs);

  /** Sends a voltage to the motor, from -12 to 12. Positive is out. */
  public void setVoltage(double volts);
}
