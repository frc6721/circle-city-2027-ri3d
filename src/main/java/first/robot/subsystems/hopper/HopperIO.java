package first.robot.subsystems.hopper;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;

/** What the hopper can sense and do. See RollerIO for how this pattern works. */
@GenerateBlank
public interface HopperIO {
  @AutoLog
  public static class HopperIOInputs {
    public boolean connected = false;
    public double velocityRpm = 0.0;
    public double appliedVolts = 0.0;
    public double currentAmps = 0.0;
  }

  /** Reads every sensor. Called once per loop. */
  public void updateInputs(HopperIOInputs inputs);

  /** Sends a voltage to the motor, from -12 to 12. */
  public void setVoltage(double volts);
}
