package first.robot.subsystems.arm;

import first.robot.subsystems.arm.ArmConstants.Gains;
import first.robot.subsystems.arm.ArmConstants.Physical;
import first.robot.subsystems.arm.ArmConstants.Setpoints;
import first.robot.util.Tuning;
import java.util.function.DoubleSupplier;
import org.littletonrobotics.junction.AutoLogOutput;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.driverstation.RobotState;
import org.wpilib.math.controller.ArmFeedforward;
import org.wpilib.math.controller.ProfiledPIDController;
import org.wpilib.util.Alert;

/** A mechanism that rotates around a pivot. Read Roller first, because it is the same pattern. */
public class Arm extends SubsystemBase {
  private final ArmIO io;
  private final ArmIOInputsAutoLogged inputs = new ArmIOInputsAutoLogged();

  /** "Profiled" means it speeds up and slows down smoothly instead of jumping to the goal. */
  private final ProfiledPIDController pid =
      new ProfiledPIDController(
          0.0, 0.0, 0.0, Tuning.speedLimits(Gains.MAX_VELOCITY, Gains.MAX_ACCELERATION));

  private final ArmFeedforward feedforward = new ArmFeedforward(0.0, 0.0, 0.0);
  private final Alert disconnectedAlert = new Alert("Arm motor is disconnected.", Alert.Level.HIGH);
  private final Alert lostPositionAlert =
      new Alert(
          "Arm lost track of its position. Move it to its starting angle, then restart the code.",
          Alert.Level.HIGH);
  private double goalDegrees = 0.0;
  private boolean wasMoving = false;

  public Arm(ArmIO io) {
    this.io = io;
  }

  /** Runs once per loop, even when the robot is disabled. */
  @Override
  public void periodic() {
    // Read the sensors and log them
    io.updateInputs(inputs);
    Logger.processInputs("Arm", inputs);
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
      goalDegrees = inputs.angleDegrees;
      pid.reset(inputs.angleDegrees);
    }
    wasMoving = canMove;

    if (canMove) {
      // Feedforward guesses the voltage. PID fixes whatever the guess got wrong.
      double pidVolts = pid.calculate(inputs.angleDegrees, goalDegrees);
      // Gravity pulls hardest when the arm is level, so the feedforward needs to know the angle
      double feedforwardVolts =
          feedforward.calculate(
              Math.toRadians(pid.getSetpoint().position), pid.getSetpoint().velocity);
      io.setVoltage(pidVolts + feedforwardVolts);
    } else {
      io.setVoltage(0.0);
    }
    Logger.recordOutput("Arm/GoalDegrees", goalDegrees);
    Logger.recordOutput("Arm/SetpointDegrees", pid.getSetpoint().position);
  }

  /** True when we are close to the goal. Only check this while a goToAngle command is running. */
  @AutoLogOutput(key = "Arm/AtGoal")
  public boolean atGoal() {
    return Math.abs(inputs.angleDegrees - goalDegrees) < Setpoints.TOLERANCE.get();
  }

  // Commands: what the rest of the robot can ask the arm to do

  /**
   * Moves to an angle. When the command ends, the arm stays at its last goal, because {@link
   * #periodic} keeps working toward it.
   */
  public Command goToAngle(DoubleSupplier degrees) {
    return run(() ->
            goalDegrees =
                Math.clamp(
                    degrees.getAsDouble(), Physical.MIN_ANGLE_DEGREES, Physical.MAX_ANGLE_DEGREES))
        .withName("Arm_GoToAngle");
  }
}
