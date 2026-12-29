package first.robot.util;

import first.robot.Constants;
import org.littletonrobotics.junction.AutoLog;
import org.littletonrobotics.junction.Logger;
import org.wpilib.math.trajectory.TrapezoidProfile;
import org.wpilib.tunable.TunableConfig;
import org.wpilib.tunable.TunableDouble;
import org.wpilib.tunable.TunableOption;
import org.wpilib.tunable.Tunables;

/**
 * Makes numbers you can change while the robot is running, without redeploying code.
 *
 * <p>In AdvantageScope, connect to the robot or simulator, turn on tuning mode, and look under
 * "Tunables". AdvantageKit logs every change.
 *
 * <p><b>Changes are lost when the code restarts.</b> When you find a number you like, copy it into
 * the constants file.
 */
public final class Tuning {
  @AutoLog
  public static class TuningInputs {
    public boolean usingSimGains = false;
  }

  private static final boolean USING_SIM_GAINS = findOutIfUsingSimGains();

  /** Saves which gains we use in the log, so replaying a simulator log uses simulator gains. */
  private static boolean findOutIfUsingSimGains() {
    TuningInputsAutoLogged inputs = new TuningInputsAutoLogged();
    inputs.usingSimGains = Constants.currentMode == Constants.Mode.SIM;
    Logger.processInputs("Tuning", inputs); // During replay, this reads the answer from the log
    return inputs.usingSimGains;
  }

  /** Makes a number that can be anything, such as a goal position or speed. */
  public static TunableDouble number(String name, double value) {
    TunableDouble number = TunableDouble.createConfig(value, config());
    Tunables.publish(name, number);
    return number;
  }

  /**
   * Makes a gain or a limit, with one starting value for the real robot and another for simulation.
   *
   * <p>Negative values are changed to 0. A negative gain pushes a mechanism away from its goal, so
   * a typing mistake could break something.
   */
  public static TunableDouble gain(String name, double real, double sim) {
    double[] value = {USING_SIM_GAINS ? sim : real};
    TunableDouble gain =
        TunableDouble.createConfig(
            () -> value[0], newValue -> value[0] = Math.max(0.0, newValue), config());
    Tunables.publish(name, gain);
    return gain;
  }

  /** Makes a gain that starts the same on the real robot and in simulation. */
  public static TunableDouble gain(String name, double value) {
    return gain(name, value, value);
  }

  /** Turns two gains into speed limits for a profiled controller. */
  public static TrapezoidProfile.Constraints speedLimits(
      TunableDouble maxVelocity, TunableDouble maxAcceleration) {
    // WPILib crashes the robot code if either limit is 0, so use a tiny number instead
    return new TrapezoidProfile.Constraints(
        Math.max(1e-6, maxVelocity.get()), Math.max(1e-6, maxAcceleration.get()));
  }

  private static TunableConfig config() {
    return TunableConfig.of(
        Constants.TUNING_ENABLED ? TunableOption.MUTABLE : TunableOption.IMMUTABLE);
  }

  private Tuning() {}
}
