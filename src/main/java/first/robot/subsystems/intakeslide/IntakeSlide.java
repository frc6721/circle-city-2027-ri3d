package first.robot.subsystems.intakeslide;

import first.robot.subsystems.intakeslide.IntakeSlideConstants.Gains;
import first.robot.subsystems.intakeslide.IntakeSlideConstants.Physical;
import first.robot.subsystems.intakeslide.IntakeSlideConstants.Setpoints;
import first.robot.util.Tuning;
import java.util.OptionalDouble;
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
 * Slides the intake out past the bumpers and back in.
 *
 * <p>This is the same code as Slide, plus {@link #squeezeIn}.
 */
public class IntakeSlide extends SubsystemBase {
  private final IntakeSlideIO io;
  private final IntakeSlideIOInputsAutoLogged inputs = new IntakeSlideIOInputsAutoLogged();

  /** "Profiled" means it speeds up and slows down smoothly instead of jumping to the goal. */
  private final ProfiledPIDController pid =
      new ProfiledPIDController(
          0.0, 0.0, 0.0, Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));

  private final SimpleMotorFeedforward feedforward = new SimpleMotorFeedforward(0.0, 0.0);
  private final Alert disconnectedAlert =
      new Alert("Intake slide motor is disconnected.", Alert.Level.HIGH);
  private final Alert lostPositionAlert =
      new Alert(
          "The intake lost track of its position. Move it all the way in, then restart the robot code.",
          Alert.Level.HIGH);
  private double goalMeters = 0.0;
  private boolean wasMoving = false;

  /** When this has a value, the motor gets this voltage and there is no goal. */
  private OptionalDouble steadyVolts = OptionalDouble.empty();

  public IntakeSlide(IntakeSlideIO io) {
    this.io = io;
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("IntakeSlide", inputs);
    disconnectedAlert.set(!inputs.connected);
    lostPositionAlert.set(inputs.connected && !inputs.positionKnown);

    // Use the latest tuning numbers
    pid.setPID(Gains.KP.get(), 0.0, Gains.KD.get());
    pid.setConstraints(Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));
    feedforward.setKs(Gains.KS.get());
    feedforward.setKv(Gains.KV.get());

    boolean canMove = RobotState.isEnabled() && inputs.connected && inputs.positionKnown;
    if (!canMove || !wasMoving || steadyVolts.isPresent()) {
      // Start from where we really are, so it never jumps toward an old goal
      goalMeters = inputs.extensionMeters;
      pid.reset(inputs.extensionMeters);
    }
    wasMoving = canMove;

    if (canMove && steadyVolts.isPresent()) {
      io.setVoltage(steadyVolts.getAsDouble());
    } else if (canMove) {
      // Feedforward guesses the voltage. PID fixes whatever the guess got wrong.
      double pidVolts = pid.calculate(inputs.extensionMeters, goalMeters);
      double feedforwardVolts = feedforward.calculate(pid.getSetpoint().velocity);
      io.setVoltage(pidVolts + feedforwardVolts);
    } else {
      io.setVoltage(0.0);
    }
    Logger.recordOutput("IntakeSlide/GoalMeters", goalMeters);
    Logger.recordOutput("IntakeSlide/SetpointMeters", pid.getSetpoint().position);
  }

  /** How far out the intake is. */
  public double getExtensionMeters() {
    return inputs.extensionMeters;
  }

  /**
   * True when we are close to the goal. Only check this while a goToExtension command is running.
   */
  @AutoLogOutput(key = "IntakeSlide/AtGoal")
  public boolean atGoal() {
    return Math.abs(inputs.extensionMeters - goalMeters) < Setpoints.TOLERANCE.get();
  }

  // Commands: what the rest of the robot can ask the intake to do

  /**
   * Moves to a distance. When the command ends, the intake stays at its last goal, because {@link
   * #periodic} keeps working toward it.
   */
  public Command goToExtension(DoubleSupplier meters) {
    return run(() ->
            goalMeters =
                Math.clamp(
                    meters.getAsDouble(),
                    Physical.MIN_EXTENSION_METERS,
                    Physical.MAX_EXTENSION_METERS))
        .withName("IntakeSlide_GoToExtension");
  }

  /**
   * Pushes in gently, to squeeze balls toward the feeder while shooting.
   *
   * <p>This uses a small, steady voltage instead of a goal. A goal would push harder and harder
   * against balls that are in the way. When the command ends, the intake stays where it is.
   */
  public Command squeezeIn() {
    return runAtVolts(() -> -Setpoints.SQUEEZE_VOLTS.get()).withName("IntakeSlide_SqueezeIn");
  }

  /** Moves very slowly at a steady voltage, to check which way the motor turns. */
  public Command checkMotor(double volts) {
    return runAtVolts(() -> volts).withName("IntakeSlide_CheckMotor");
  }

  private Command runAtVolts(DoubleSupplier volts) {
    return run(() -> steadyVolts = OptionalDouble.of(volts.getAsDouble()))
        .finallyDo(() -> steadyVolts = OptionalDouble.empty());
  }
}
