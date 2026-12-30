package first.robot.subsystems.hopper;

import first.robot.subsystems.hopper.HopperConstants.Gains;
import first.robot.subsystems.hopper.HopperConstants.Setpoints;
import java.util.function.DoubleSupplier;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.driverstation.RobotState;
import org.wpilib.math.controller.PIDController;
import org.wpilib.math.controller.SimpleMotorFeedforward;
import org.wpilib.util.Alert;

/** The rollers on the floor of the hopper. Positive speeds move balls toward the feeder. */
public class Hopper extends SubsystemBase {
  private final HopperIO io;
  private final HopperIOInputsAutoLogged inputs = new HopperIOInputsAutoLogged();
  private final PIDController pid = new PIDController(0.0, 0.0, 0.0);
  private final SimpleMotorFeedforward feedforward = new SimpleMotorFeedforward(0.0, 0.0);
  private final Alert disconnectedAlert =
      new Alert("Hopper motor is disconnected.", Alert.Level.HIGH);
  private double goalRpm = 0.0;

  public Hopper(HopperIO io) {
    this.io = io;
    setDefaultCommand(stop());
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("Hopper", inputs);
    disconnectedAlert.set(!inputs.connected);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    feedforward.setKs(Gains.KS.get());
    feedforward.setKv(Gains.KV.get());

    if (RobotState.isDisabled()) {
      stopMotor();
    }
    Logger.recordOutput("Hopper/GoalRpm", goalRpm);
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

  // Commands: what the rest of the robot can ask the hopper to do

  /** Spins at a speed until the command is stopped. */
  public Command runAtSpeed(DoubleSupplier rpm) {
    return run(() -> runAt(rpm.getAsDouble()))
        .finallyDo(this::stopMotor)
        .withName("Hopper_RunAtSpeed");
  }

  /** Moves balls toward the feeder. */
  public Command feed() {
    return runAtSpeed(Setpoints.FEED_RPM).withName("Hopper_Feed");
  }

  /** Moves balls back toward the intake. */
  public Command spit() {
    return runAtSpeed(Setpoints.SPIT_RPM).withName("Hopper_Spit");
  }

  /** Stops the rollers. This runs whenever nothing else is using them. */
  public Command stop() {
    return run(this::stopMotor).withName("Hopper_Stop");
  }

  /** Turns very slowly at a steady voltage, to check which way the motors turn. */
  public Command checkMotor(double volts) {
    return run(() -> io.setVoltage(volts)).finallyDo(this::stopMotor).withName("Hopper_CheckMotor");
  }
}
