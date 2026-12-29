package first.robot.subsystems.slide;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;

/** What the slide can sense and do. See RollerIO for how this pattern works. */
@GenerateBlank
public interface SlideIO {
  @AutoLog
  public static class SlideIOInputs {
    public boolean connected = false;
    public double extensionMeters = 0.0;
    public double velocityMetersPerSec = 0.0;
    public double appliedVolts = 0.0;
    public double currentAmps = 0.0;
  }

  /** Reads every sensor. Called once per loop. */
  public void updateInputs(SlideIOInputs inputs);

  /** Sends a voltage to the motor, from -12 to 12. Positive is out. */
  public void setVoltage(double volts);
}
