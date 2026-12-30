package first.robot.commands;

import first.robot.Constants;
import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.feeder.Feeder;
import first.robot.subsystems.flywheel.Flywheel;
import first.robot.subsystems.flywheel.FlywheelConstants;
import first.robot.subsystems.flywheel.FlywheelConstants.ShotTable;
import first.robot.subsystems.hopper.Hopper;
import first.robot.subsystems.intakeroller.IntakeRoller;
import first.robot.subsystems.intakeslide.IntakeSlide;
import first.robot.subsystems.intakeslide.IntakeSlideConstants;
import first.robot.util.Hub;
import first.robot.util.Tuning;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.tunable.TunableDouble;

/** Everything the big dumper does that needs more than one mechanism at a time. */
public class BigDumperCommands {
  /** How close to the hub we have to point before we shoot. */
  public static final TunableDouble AIM_TOLERANCE_DEGREES =
      Tuning.number("Shooting/AimToleranceDegrees", 5.0);

  /**
   * After this long we shoot anyway, so a small problem can't stop the whole match. It is longer
   * for first tests, because the robot needs more time to turn around slowly.
   */
  public static final double GET_READY_TIMEOUT_SECONDS = Constants.SLOW_FOR_FIRST_TESTS ? 4.0 : 2.0;

  /** Wait this long before squeezing, so the first balls can leave. */
  private static final double SQUEEZE_DELAY_SECONDS = 1.5;

  private final Drive drive;
  private final IntakeSlide intakeSlide;
  private final IntakeRoller intakeRoller;
  private final Hopper hopper;
  private final Feeder feeder;
  private final Flywheel flywheel;

  public BigDumperCommands(
      Drive drive,
      IntakeSlide intakeSlide,
      IntakeRoller intakeRoller,
      Hopper hopper,
      Feeder feeder,
      Flywheel flywheel) {
    this.drive = drive;
    this.intakeSlide = intakeSlide;
    this.intakeRoller = intakeRoller;
    this.hopper = hopper;
    this.feeder = feeder;
    this.flywheel = flywheel;
  }

  /** Slides the intake out and pulls balls in. The intake stays out when this ends. */
  public Command collect() {
    return Commands.parallel(
            intakeSlide.goToExtension(IntakeSlideConstants.Setpoints.OUT), intakeRoller.intake())
        .withName("BigDumper_Collect");
  }

  /** Slides the intake in. The rollers turn for a second, so balls don't get stuck in the way. */
  public Command stowIntake() {
    return Commands.parallel(
            intakeSlide.goToExtension(IntakeSlideConstants.Setpoints.IN),
            intakeRoller.intake().withTimeout(1.0))
        .withName("BigDumper_StowIntake");
  }

  /** Runs everything backward to push balls out the front. */
  public Command spit() {
    return Commands.parallel(
            intakeSlide.goToExtension(IntakeSlideConstants.Setpoints.OUT),
            intakeRoller.spit(),
            hopper.spit(),
            feeder.spit())
        .withName("BigDumper_Spit");
  }

  /** Shoots at one speed. This doesn't aim, so it works even if the robot is lost. */
  public Command fixedShot() {
    return Commands.parallel(
            flywheel.runAtSpeed(FlywheelConstants.Setpoints.FIXED_SHOT_RPM),
            feedWhen(flywheel::atSpeed),
            squeezeBalls())
        .withName("BigDumper_FixedShot");
  }

  /**
   * Turns the shooter toward the hub, picks a speed for the distance, and shoots. The driver can
   * still move the robot with the left stick.
   */
  public Command aimAndShoot(DoubleSupplier stickX, DoubleSupplier stickY) {
    return Commands.parallel(
            DriveCommands.joystickDriveAtAngle(
                drive, stickX, stickY, () -> Hub.getShootingDirection(drive.getPose())),
            flywheel.runAtSpeed(() -> ShotTable.getRpm(Hub.getDistanceMeters(drive.getPose()))),
            feedWhen(() -> flywheel.atSpeed() && isAimed()),
            squeezeBalls())
        .withName("BigDumper_AimAndShoot");
  }

  private boolean isAimed() {
    double error = Hub.getAimErrorDegrees(drive.getPose());
    Logger.recordOutput("Shooting/AimErrorDegrees", error);
    return error < AIM_TOLERANCE_DEGREES.get();
  }

  /** Waits until we are ready, then sends balls to the flywheel. */
  private Command feedWhen(BooleanSupplier ready) {
    return Commands.sequence(
        Commands.waitUntil(ready).withTimeout(GET_READY_TIMEOUT_SECONDS),
        Commands.parallel(feeder.feed(), hopper.feed()));
  }

  /** Pushes the intake in gently, so the last balls reach the feeder. */
  private Command squeezeBalls() {
    return Commands.sequence(
        Commands.waitSeconds(SQUEEZE_DELAY_SECONDS),
        Commands.parallel(intakeSlide.squeezeIn(), intakeRoller.squeeze()));
  }
}
