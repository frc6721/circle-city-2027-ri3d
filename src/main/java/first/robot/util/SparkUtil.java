// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot.util;

import com.revrobotics.REVLibError;
import com.revrobotics.RelativeEncoder;
import com.revrobotics.spark.SparkBase;
import com.revrobotics.util.Signal;
import java.util.function.Supplier;
import org.wpilib.system.Timer;
import org.wpilib.util.Alert;

public class SparkUtil {
  private static final Alert settingsFailedAlert =
      new Alert(
          "A SPARK did not accept its settings. Check its wiring, then restart the robot code.",
          Alert.Level.HIGH);

  /** Attempts to run the command until no error is produced. */
  public static void tryUntilOk(int maxAttempts, Supplier<REVLibError> command) {
    for (int i = 0; i < maxAttempts; i++) {
      var error = command.get();
      if (error == REVLibError.kOk) {
        return;
      }
    }
    // Without its settings, a motor might ignore its current limit or soft limits
    settingsFailedAlert.set(true);
  }

  /**
   * Tells the encoder where the mechanism is when the robot turns on.
   *
   * <p>The motor controller remembers its position until it loses power. If only our code
   * restarted, the mechanism may have moved, so we keep the position it already has.
   */
  public static void setStartingPosition(
      SparkBase spark, RelativeEncoder encoder, double motorTurns) {
    // Wait up to a second for the first message. If none comes, the mechanism won't move.
    for (int i = 0; i < 100 && !spark.getStickyWarnings().isValid(); i++) {
      Timer.delay(0.01);
    }
    if (spark.getStickyWarnings().isValid() && hasLostPower(spark)) {
      tryUntilOk(5, () -> encoder.setPosition(motorTurns));
      tryUntilOk(5, spark::clearFaults);
    }
  }

  /**
   * True if the motor controller has lost power since we last called clearFaults. When that happens
   * it forgets its encoder position. Also true if we haven't heard from it yet, to be safe.
   */
  public static boolean hasLostPower(SparkBase spark) {
    Signal<SparkBase.Warnings> warnings = spark.getStickyWarnings();
    return !warnings.isValid() || warnings.get().hasReset;
  }
}
