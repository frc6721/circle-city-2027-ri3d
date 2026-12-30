package first.robot.subsystems.slide;

import first.robot.subsystems.slide.SlideConstants.Gains;
import first.robot.subsystems.slide.SlideConstants.Physical;
import first.robot.subsystems.slide.SlideConstants.Setpoints;
import first.robot.util.Tuning;
import java.util.function.DoubleSupplier;
import org.littletonrobotics.junction.AutoLogOutput;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.driverstation.RobotState;
import org.wpilib.math.controller.ProfiledPIDController;
import org.wpilib.math.controller.SimpleMotorFeedforward;
import org.wpilib.util.Alert;

/**
 * A mechanism that slides in and out, such as an extending intake.
 *
 * <p>This is almost the same code as Elevator, without gravity. They are separate on purpose, so
 * you can copy one and delete the other. If you fix a bug here, check whether Elevator has it too.
 */
public class Slide extends SubsystemBase {
  private final SlideIO io;
  private final SlideIOInputsAutoLogged inputs = new SlideIOInputsAutoLogged();

  /** "Profiled" means it speeds up and slows down smoothly instead of jumping to the goal. */
  private final ProfiledPIDController pid =
      new ProfiledPIDController(
          0.0, 0.0, 0.0, Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));

  private final SimpleMotorFeedforward feedforward = new SimpleMotorFeedforward(0.0, 0.0);
  private final Alert disconnectedAlert =
      new Alert("Slide motor is disconnected.", Alert.Level.HIGH);
  private final Alert lostPositionAlert =
      new Alert(
          "Slide lost track of its position. Move it all the way in, then restart the robot code.",
          Alert.Level.HIGH);
  private double goalMeters = 0.0;
  private boolean wasMoving = false;

  public Slide(SlideIO io) {
    this.io = io;
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("Slide", inputs);
    disconnectedAlert.set(!inputs.connected);
    lostPositionAlert.set(inputs.connected && !inputs.positionKnown);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    pid.setConstraints(Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));
    feedforward.setKs(Gains.KS.get());
    feedforward.setKv(Gains.KV.get());

    boolean canMove = RobotState.isEnabled() && inputs.connected && inputs.positionKnown;
    if (!canMove || !wasMoving) {
      // Start from where we really are, so it never jumps toward an old goal
      goalMeters = inputs.extensionMeters;
      pid.reset(inputs.extensionMeters);
    }
    wasMoving = canMove;

    if (canMove) {
      // Feedforward guesses the voltage. PID fixes whatever the guess got wrong.
      double pidVolts = pid.calculate(inputs.extensionMeters, goalMeters);
      double feedforwardVolts = feedforward.calculate(pid.getSetpoint().velocity);
      io.setVoltage(pidVolts + feedforwardVolts);
    } else {
      io.setVoltage(0.0);
    }
    Logger.recordOutput("Slide/GoalMeters", goalMeters);
    Logger.recordOutput("Slide/SetpointMeters", pid.getSetpoint().position);
  }

  /**
   * True when we are close to the goal. Only check this while a goToExtension command is running.
   */
  @AutoLogOutput(key = "Slide/AtGoal")
  public boolean atGoal() {
    return Math.abs(inputs.extensionMeters - goalMeters) < Setpoints.TOLERANCE.get();
  }

  // Commands: what the rest of the robot can ask the slide to do

  /**
   * Moves to a distance. When the command ends, the slide stays at its last goal, because {@link
   * #periodic} keeps working toward it.
   */
  public Command goToExtension(DoubleSupplier meters) {
    return run(() ->
            goalMeters =
                Math.clamp(
                    meters.getAsDouble(),
                    Physical.MIN_EXTENSION_METERS,
                    Physical.MAX_EXTENSION_METERS))
        .withName("Slide_GoToExtension");
  }
}
