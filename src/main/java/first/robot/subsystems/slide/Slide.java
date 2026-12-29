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
  private double goalMeters = 0.0;

  public Slide(SlideIO io) {
    this.io = io;
    setDefaultCommand(hold());
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("Slide", inputs);
    disconnectedAlert.set(!inputs.connected);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    pid.setConstraints(Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));
    feedforward.setKs(Gains.KS.get());
    feedforward.setKv(Gains.KV.get());

    if (RobotState.isDisabled()) {
      // Stay where we are when the robot is enabled again, instead of jumping to the old goal
      goalMeters = inputs.extensionMeters;
      pid.reset(inputs.extensionMeters);
      io.setVoltage(0.0);
    }
    Logger.recordOutput("Slide/GoalMeters", goalMeters);
    Logger.recordOutput("Slide/SetpointMeters", pid.getSetpoint().position);
  }

  private void moveToward(double extensionMeters) {
    goalMeters =
        Math.clamp(extensionMeters, Physical.MIN_EXTENSION_METERS, Physical.MAX_EXTENSION_METERS);
    double pidVolts = pid.calculate(inputs.extensionMeters, goalMeters);
    double feedforwardVolts = feedforward.calculate(pid.getSetpoint().velocity);
    io.setVoltage(pidVolts + feedforwardVolts);
  }

  /**
   * True when we are close to the goal. Only check this while a goToExtension command is running.
   */
  @AutoLogOutput(key = "Slide/AtGoal")
  public boolean atGoal() {
    return Math.abs(inputs.extensionMeters - goalMeters) < Setpoints.TOLERANCE.get();
  }

  // Commands: what the rest of the robot can ask the slide to do

  /** Moves to a distance and stays there until another command takes over. */
  public Command goToExtension(DoubleSupplier meters) {
    return run(() -> moveToward(meters.getAsDouble())).withName("Slide_GoToExtension");
  }

  /** Stays at the last goal. This runs whenever nothing else is using the slide. */
  public Command hold() {
    return run(() -> moveToward(goalMeters)).withName("Slide_Hold");
  }
}
