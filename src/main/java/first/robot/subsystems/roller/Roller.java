package first.robot.subsystems.roller;

import first.robot.subsystems.roller.RollerConstants.Gains;
import first.robot.subsystems.roller.RollerConstants.Setpoints;
import java.util.function.DoubleSupplier;
import org.littletonrobotics.junction.AutoLogOutput;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.driverstation.RobotState;
import org.wpilib.math.controller.PIDController;
import org.wpilib.math.controller.SimpleMotorFeedforward;
import org.wpilib.util.Alert;

/**
 * A spinning mechanism: an intake, a feeder or a shooter.
 *
 * <p>This is the simplest mechanism in the project, so read it first. The others follow the same
 * pattern.
 */
public class Roller extends SubsystemBase {
  private final RollerIO io;
  private final RollerIOInputsAutoLogged inputs = new RollerIOInputsAutoLogged();
  private final PIDController pid = new PIDController(0.0, 0.0, 0.0);
  private final SimpleMotorFeedforward feedforward = new SimpleMotorFeedforward(0.0, 0.0);
  private final Alert disconnectedAlert =
      new Alert("Roller motor is disconnected.", Alert.Level.HIGH);
  private double goalRpm = 0.0;

  public Roller(RollerIO io) {
    this.io = io;
    setDefaultCommand(stop());
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("Roller", inputs);
    disconnectedAlert.set(!inputs.connected);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    feedforward.setKs(Gains.KS.get());
    feedforward.setKv(Gains.KV.get());

    if (RobotState.isDisabled()) {
      stopMotor();
    }
    Logger.recordOutput("Roller/GoalRpm", goalRpm);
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

  /** True when the roller is running and close to the speed we asked for. */
  @AutoLogOutput(key = "Roller/AtSpeed")
  public boolean atSpeed() {
    return goalRpm != 0.0 && Math.abs(inputs.velocityRpm - goalRpm) < Setpoints.TOLERANCE_RPM.get();
  }

  // Commands: what the rest of the robot can ask the roller to do

  /** Spins at a speed until the command is stopped. */
  public Command runAtSpeed(DoubleSupplier rpm) {
    return run(() -> runAt(rpm.getAsDouble()))
        .finallyDo(this::stopMotor)
        .withName("Roller_RunAtSpeed");
  }

  public Command intake() {
    return runAtSpeed(Setpoints.INTAKE_RPM).withName("Roller_Intake");
  }

  public Command eject() {
    return runAtSpeed(Setpoints.EJECT_RPM).withName("Roller_Eject");
  }

  /** Lets the roller coast to a stop. This runs whenever nothing else is using the roller. */
  public Command stop() {
    return run(this::stopMotor).withName("Roller_Stop");
  }
}
