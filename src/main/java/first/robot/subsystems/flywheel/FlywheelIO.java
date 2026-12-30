package first.robot.subsystems.flywheel;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;

/** What the flywheel can sense and do. See RollerIO for how this pattern works. */
@GenerateBlank
public interface FlywheelIO {
  @AutoLog
  public static class FlywheelIOInputs {
    /** False if either motor stops answering. */
    public boolean connected = false;

    public double velocityRpm = 0.0;
    public double appliedVolts = 0.0;

    /** Both motors added together. */
    public double currentAmps = 0.0;
  }

  /** Reads every sensor. Called once per loop. */
  public void updateInputs(FlywheelIOInputs inputs);

  /** Sends a voltage to both motors, from -12 to 12. */
  public void setVoltage(double volts);
}
