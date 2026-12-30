package first.robot.subsystems.intakeroller;

import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.GenerateBlank;

/** What the intake roller can sense and do. See RollerIO for how this pattern works. */
@GenerateBlank
public interface IntakeRollerIO {
  @AutoLog
  public static class IntakeRollerIOInputs {
    /** False if either motor stops answering. */
    public boolean connected = false;

    public double velocityRpm = 0.0;
    public double appliedVolts = 0.0;

    /** Both motors added together. */
    public double currentAmps = 0.0;
  }

  /** Reads every sensor. Called once per loop. */
  public void updateInputs(IntakeRollerIOInputs inputs);

  /** Sends a voltage to both motors, from -12 to 12. */
  public void setVoltage(double volts);
}
