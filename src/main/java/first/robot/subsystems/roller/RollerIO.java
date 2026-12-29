package first.robot.subsystems.roller;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;

/**
 * What the roller can sense and do. IO means "input/output".
 *
 * <p>{@link RollerIOSpark} does this with a real motor and {@link RollerIOSim} does it with
 * physics. {@link Roller} can't tell the difference.
 */
@GenerateBlank // Writes RollerIOBlank, a version that does nothing. Log replay uses it.
public interface RollerIO {
  @AutoLog // Writes RollerIOInputsAutoLogged, which logs every value below.
  public static class RollerIOInputs {
    public boolean connected = false;
    public double velocityRpm = 0.0;
    public double appliedVolts = 0.0;
    public double currentAmps = 0.0;
  }

  /** Reads every sensor. Called once per loop. */
  public void updateInputs(RollerIOInputs inputs);

  /** Sends a voltage to the motor, from -12 to 12. */
  public void setVoltage(double volts);
}
