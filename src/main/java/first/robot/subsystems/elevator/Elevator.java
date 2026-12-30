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
  private final Alert lostPositionAlert =
      new Alert(
          "Elevator lost track of its position. Move it all the way down, then restart the robot code.",
          Alert.Level.HIGH);
  private double goalMeters = 0.0;
  private boolean wasMoving = false;

  public Elevator(ElevatorIO io) {
    this.io = io;
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("Elevator", inputs);
    disconnectedAlert.set(!inputs.connected);
    lostPositionAlert.set(inputs.connected && !inputs.positionKnown);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    pid.setConstraints(Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));
    feedforward.setKs(Gains.KS.get());
    feedforward.setKg(Gains.KG.get());
    feedforward.setKv(Gains.KV.get());

    boolean canMove = RobotState.isEnabled() && inputs.connected && inputs.positionKnown;
    if (!canMove || !wasMoving) {
      // Start from where we really are, so it never jumps toward an old goal
      goalMeters = inputs.heightMeters;
      pid.reset(inputs.heightMeters);
    }
    wasMoving = canMove;

    if (canMove) {
      // Feedforward guesses the voltage. PID fixes whatever the guess got wrong.
      double pidVolts = pid.calculate(inputs.heightMeters, goalMeters);
      double feedforwardVolts = feedforward.calculate(pid.getSetpoint().velocity);
      io.setVoltage(pidVolts + feedforwardVolts);
    } else {
      io.setVoltage(0.0);
    }
    Logger.recordOutput("Elevator/GoalMeters", goalMeters);
    Logger.recordOutput("Elevator/SetpointMeters", pid.getSetpoint().position);
  }

  /** True when we are close to the goal. Only check this while a goToHeight command is running. */
  @AutoLogOutput(key = "Elevator/AtGoal")
  public boolean atGoal() {
    return Math.abs(inputs.heightMeters - goalMeters) < Setpoints.TOLERANCE.get();
  }

  // Commands: what the rest of the robot can ask the elevator to do

  /**
   * Moves to a height. When the command ends, the elevator stays at its last goal, because {@link
   * #periodic} keeps working toward it.
   */
  public Command goToHeight(DoubleSupplier meters) {
    return run(() ->
            goalMeters =
                Math.clamp(
                    meters.getAsDouble(), Physical.MIN_HEIGHT_METERS, Physical.MAX_HEIGHT_METERS))
        .withName("Elevator_GoToHeight");
  }
}
