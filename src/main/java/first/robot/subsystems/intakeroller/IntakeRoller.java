package first.robot.subsystems.intakeroller;

import first.robot.subsystems.intakeroller.IntakeRollerConstants.Gains;
import first.robot.subsystems.intakeroller.IntakeRollerConstants.Setpoints;
import java.util.function.DoubleSupplier;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.driverstation.RobotState;
import org.wpilib.math.controller.PIDController;
import org.wpilib.math.controller.SimpleMotorFeedforward;
import org.wpilib.util.Alert;

/** The rollers at the front of the intake that grab balls. Positive speeds pull balls in. */
public class IntakeRoller extends SubsystemBase {
  private final IntakeRollerIO io;
  private final IntakeRollerIOInputsAutoLogged inputs = new IntakeRollerIOInputsAutoLogged();
  private final PIDController pid = new PIDController(0.0, 0.0, 0.0);
  private final SimpleMotorFeedforward feedforward = new SimpleMotorFeedforward(0.0, 0.0);
  private final Alert disconnectedAlert =
      new Alert("An intake roller motor is disconnected.", Alert.Level.HIGH);
  private double goalRpm = 0.0;

  public IntakeRoller(IntakeRollerIO io) {
    this.io = io;
    setDefaultCommand(stop());
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("IntakeRoller", inputs);
    disconnectedAlert.set(!inputs.connected);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    feedforward.setKs(Gains.KS.get());
    feedforward.setKv(Gains.KV.get());

    if (RobotState.isDisabled()) {
      stopMotor();
    }
    Logger.recordOutput("IntakeRoller/GoalRpm", goalRpm);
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

  // Commands: what the rest of the robot can ask the intake roller to do

  /** Spins at a speed until the command is stopped. */
  public Command runAtSpeed(DoubleSupplier rpm) {
    return run(() -> runAt(rpm.getAsDouble()))
        .finallyDo(this::stopMotor)
        .withName("IntakeRoller_RunAtSpeed");
  }

  /** Pulls balls in. */
  public Command intake() {
    return runAtSpeed(Setpoints.INTAKE_RPM).withName("IntakeRoller_Intake");
  }

  /** Pushes balls back out. */
  public Command spit() {
    return runAtSpeed(Setpoints.SPIT_RPM).withName("IntakeRoller_Spit");
  }

  /** Turns slowly, to keep balls from falling out while the intake squeezes them. */
  public Command squeeze() {
    return runAtSpeed(Setpoints.SQUEEZE_RPM).withName("IntakeRoller_Squeeze");
  }

  /** Lets the rollers coast to a stop. This runs whenever nothing else is using them. */
  public Command stop() {
    return run(this::stopMotor).withName("IntakeRoller_Stop");
  }

  /** Turns very slowly at a steady voltage, to check which way the motors turn. */
  public Command checkMotor(double volts) {
    return run(() -> io.setVoltage(volts))
        .finallyDo(this::stopMotor)
        .withName("IntakeRoller_CheckMotor");
  }
}
