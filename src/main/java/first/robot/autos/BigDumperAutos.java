package first.robot.autos;

import first.robot.commands.BigDumperCommands;
import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.feeder.Feeder;
import first.robot.subsystems.flywheel.Flywheel;
import first.robot.subsystems.hopper.Hopper;
import first.robot.subsystems.intakeroller.IntakeRoller;
import first.robot.subsystems.intakeslide.IntakeSlide;
import first.robot.util.Hub;
import first.robot.util.OpModeChooser;
import java.util.Set;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.geometry.Rotation2d;

/**
 * The autos for the big dumper. They work for both alliances, because every spot is measured from
 * our own hub.
 */
public class BigDumperAutos {
  // TODO: Check these spots on a real field. Nothing stops the robot from hitting things.
  /** The robot's center when its back bumper is almost touching the hub. */
  public static final double START_METERS = 1.07;

  private static final double SHOOT_METERS = 2.7;
  private static final double COLLECT_METERS = 3.6;

  /** Shooting from this angle keeps the robot away from the tower. */
  private static final Rotation2d SIDE = Rotation2d.fromDegrees(45.0);

  private final OpModeChooser<Command> chooser = new OpModeChooser<>(RobotMode.AUTONOMOUS);
  private final Drive drive;
  private final BigDumperCommands commands;

  public BigDumperAutos(Drive drive, BigDumperCommands commands) {
    this.drive = drive;
    this.commands = commands;
    // The default does nothing, so the robot never moves by surprise
    chooser.addDefault("Do Nothing", Commands.none().withName("DoNothing"));
    chooser.add("Shoot", shoot());
    chooser.add("Shoot Collect Shoot", shootCollectShoot());
  }

  /** Adds choices that turn one motor at a time. */
  public void addMotorChecks(
      IntakeSlide intakeSlide,
      IntakeRoller intakeRoller,
      Hopper hopper,
      Feeder feeder,
      Flywheel flywheel) {
    MotorChecks.addTo(chooser, drive, intakeSlide, intakeRoller, hopper, feeder, flywheel);
  }

  /** The auto picked in the Driver Station. */
  public Command getSelected() {
    return chooser.get();
  }

  /** Tells the robot it is in the middle of our side of the hub, with its back against the hub. */
  public static Command resetToHub(Drive drive) {
    return Commands.runOnce(
            () -> drive.setPose(Hub.getShootingPose(START_METERS, Rotation2d.ZERO)), drive)
        .withName("Drive_ResetToHub");
  }

  /** Backs away from the hub and shoots the balls we start with. */
  private Command shoot() {
    return Commands.sequence(
            resetToHub(drive), driveTo(SHOOT_METERS, Rotation2d.ZERO), shootFor(5.0))
        .withName("Auto_Shoot");
  }

  /** Shoots, collects more balls on the way back toward our drivers, and shoots again. */
  private Command shootCollectShoot() {
    return Commands.sequence(
            resetToHub(drive),
            driveTo(SHOOT_METERS, SIDE),
            shootFor(4.0),
            Commands.deadline(
                Commands.sequence(driveTo(COLLECT_METERS, SIDE), Commands.waitSeconds(0.5)),
                commands.collect()),
            driveTo(SHOOT_METERS, SIDE),
            shootFor(4.0))
        .withName("Auto_ShootCollectShoot");
  }

  private Command shootFor(double seconds) {
    return commands.aimAndShoot(() -> 0.0, () -> 0.0).withTimeout(seconds);
  }

  /** Works out the spot when the auto starts, because we don't know our alliance before that. */
  private Command driveTo(double distanceMeters, Rotation2d angle) {
    return Commands.defer(
        () -> DriveToPose.driveToPose(drive, Hub.getShootingPose(distanceMeters, angle)),
        Set.of(drive));
  }
}
