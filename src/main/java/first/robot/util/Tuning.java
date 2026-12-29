package first.robot.util;

import first.robot.Constants;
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
  /** Makes a number with one starting value for the real robot and another for simulation. */
  public static TunableDouble number(String name, double real, double sim) {
    return number(name, Constants.currentMode == Constants.Mode.SIM ? sim : real);
  }

  /** Makes a number that starts the same on the real robot and in simulation. */
  public static TunableDouble number(String name, double value) {
    TunableDouble number =
        TunableDouble.createConfig(
            value,
            TunableConfig.of(
                Constants.TUNING_ENABLED ? TunableOption.MUTABLE : TunableOption.IMMUTABLE));
    Tunables.publish(name, number);
    return number;
  }

  private Tuning() {}
}
