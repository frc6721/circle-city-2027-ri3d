package first.robot.subsystems.elevator;

import first.robot.subsystems.elevator.ElevatorConstants.Gains;
import first.robot.subsystems.elevator.ElevatorConstants.Physical;
import first.robot.subsystems.elevator.ElevatorConstants.Setpoints;
import first.robot.util.Tuning;
import java.util.function.DoubleSupplier;
import org.littletonrobotics.junction.AutoLogOutput;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.driverstation.RobotState;
import org.wpilib.math.controller.ElevatorFeedforward;
import org.wpilib.math.controller.ProfiledPIDController;
import org.wpilib.util.Alert;

/** A mechanism that moves up and down. Read Roller first, because this follows the same pattern. */
public class Elevator extends SubsystemBase {
  private final ElevatorIO io;
  private final ElevatorIOInputsAutoLogged inputs = new ElevatorIOInputsAutoLogged();

  /** "Profiled" means it speeds up and slows down smoothly instead of jumping to the goal. */
  private final ProfiledPIDController pid =
      new ProfiledPIDController(
          0.0, 0.0, 0.0, Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));

  private final ElevatorFeedforward feedforward = new ElevatorFeedforward(0.0, 0.0, 0.0);
  private final Alert disconnectedAlert =
      new Alert("Elevator motor is disconnected.", Alert.Level.HIGH);
  private double goalMeters = 0.0;

  public Elevator(ElevatorIO io) {
    this.io = io;
    setDefaultCommand(hold());
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("Elevator", inputs);
    disconnectedAlert.set(!inputs.connected);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    pid.setConstraints(Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));
    feedforward.setKs(Gains.KS.get());
    feedforward.setKg(Gains.KG.get());
    feedforward.setKv(Gains.KV.get());

    if (RobotState.isDisabled()) {
      // Stay where we are when the robot is enabled again, instead of jumping to the old goal
      goalMeters = inputs.heightMeters;
      pid.reset(inputs.heightMeters);
      io.setVoltage(0.0);
    }
    Logger.recordOutput("Elevator/GoalMeters", goalMeters);
    Logger.recordOutput("Elevator/SetpointMeters", pid.getSetpoint().position);
  }

  private void moveToward(double heightMeters) {
    goalMeters = Math.clamp(heightMeters, Physical.MIN_HEIGHT_METERS, Physical.MAX_HEIGHT_METERS);
    double pidVolts = pid.calculate(inputs.heightMeters, goalMeters);
    double feedforwardVolts = feedforward.calculate(pid.getSetpoint().velocity);
    io.setVoltage(pidVolts + feedforwardVolts);
  }

  /** True when we are close to the goal. Only check this while a goToHeight command is running. */
  @AutoLogOutput(key = "Elevator/AtGoal")
  public boolean atGoal() {
    return Math.abs(inputs.heightMeters - goalMeters) < Setpoints.TOLERANCE.get();
  }

  // Commands: what the rest of the robot can ask the elevator to do

  /** Moves to a height and stays there until another command takes over. */
  public Command goToHeight(DoubleSupplier meters) {
    return run(() -> moveToward(meters.getAsDouble())).withName("Elevator_GoToHeight");
  }

  /** Stays at the last goal. This runs whenever nothing else is using the elevator. */
  public Command hold() {
    return run(() -> moveToward(goalMeters)).withName("Elevator_Hold");
  }
}
