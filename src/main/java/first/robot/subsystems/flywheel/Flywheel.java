package first.robot.subsystems.flywheel;

import first.robot.subsystems.flywheel.FlywheelConstants.Gains;
import first.robot.subsystems.flywheel.FlywheelConstants.Setpoints;
import java.util.function.DoubleSupplier;
import org.littletonrobotics.junction.AutoLogOutput;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.driverstation.RobotState;
import org.wpilib.math.controller.PIDController;
import org.wpilib.math.controller.SimpleMotorFeedforward;
import org.wpilib.util.Alert;

/** The fast wheels that launch balls. The hood above them does not move. */
public class Flywheel extends SubsystemBase {
  private final FlywheelIO io;
  private final FlywheelIOInputsAutoLogged inputs = new FlywheelIOInputsAutoLogged();
  private final PIDController pid = new PIDController(0.0, 0.0, 0.0);
  private final SimpleMotorFeedforward feedforward = new SimpleMotorFeedforward(0.0, 0.0);
  private final Alert disconnectedAlert =
      new Alert("A flywheel motor is disconnected.", Alert.Level.HIGH);
  private double goalRpm = 0.0;

  public Flywheel(FlywheelIO io) {
    this.io = io;
    setDefaultCommand(stop());
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("Flywheel", inputs);
    disconnectedAlert.set(!inputs.connected);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    feedforward.setKs(Gains.KS.get());
    feedforward.setKv(Gains.KV.get());

    if (RobotState.isDisabled()) {
      stopMotor();
    }
    Logger.recordOutput("Flywheel/GoalRpm", goalRpm);
  }

  private void runAt(double rpm) {
    goalRpm = rpm;
    // Feedforward guesses the voltage. PID fixes whatever the guess got wrong.
    io.setVoltage(feedforward.calculate(rpm) + pid.calculate(inputs.velocityRpm, rpm));
  }

  private void stopMotor() {
    goalRpm = 0.0;
    pid.reset();
    io.setVoltage(0.0);
  }

  public double getVelocityRpm() {
    return inputs.velocityRpm;
  }

  /** True when the flywheel is running and close to the speed we asked for. */
  @AutoLogOutput(key = "Flywheel/AtSpeed")
  public boolean atSpeed() {
    return goalRpm != 0.0 && Math.abs(inputs.velocityRpm - goalRpm) < Setpoints.TOLERANCE_RPM.get();
  }

  // Commands: what the rest of the robot can ask the flywheel to do

  /** Spins at a speed, plus the trim, until the command is stopped. */
  public Command runAtSpeed(DoubleSupplier rpm) {
    return run(() -> runAt(rpm.getAsDouble() + Setpoints.TRIM_RPM.get()))
        .finallyDo(this::stopMotor)
        .withName("Flywheel_RunAtSpeed");
  }

  /** Lets the wheels coast to a stop. This runs whenever nothing else is using them. */
  public Command stop() {
    return run(this::stopMotor).withName("Flywheel_Stop");
  }

  /** Turns very slowly at a steady voltage, to check which way the motors turn. */
  public Command checkMotor(double volts) {
    return run(() -> io.setVoltage(volts))
        .finallyDo(this::stopMotor)
        .withName("Flywheel_CheckMotor");
  }
}
