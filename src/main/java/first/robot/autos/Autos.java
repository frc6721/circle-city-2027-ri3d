package first.robot.autos;

import first.robot.commands.DriveCommands;
import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.roller.Roller;
import first.robot.util.OpModeChooser;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.command2.sysid.SysIdRoutine.Direction;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.kinematics.ChassisVelocities;

/** The list of autos. Pick one in the Driver Station. */
public class Autos {
  // TODO: After kickoff, put real field positions here. (0, 0) is the center of the field and X
  // points toward the blue alliance. These only work from one side until you flip them for the
  // other alliance.
  private static final Pose2d START = new Pose2d(0.0, 0.0, Rotation2d.fromDegrees(0.0));
  private static final Pose2d SCORE = new Pose2d(1.5, 0.5, Rotation2d.fromDegrees(45.0));

  private final OpModeChooser<Command> chooser = new OpModeChooser<>(RobotMode.AUTONOMOUS);

  public Autos(Drive drive, Roller roller) {
    // The default does nothing, so the robot never moves by surprise
    chooser.addDefault("Do Nothing", Commands.none().withName("DoNothing"));
    chooser.add("Drive Forward", driveForward(drive));
    chooser.add("Score And Return", scoreAndReturn(drive, roller));

    // These measure numbers for DriveConstants. They are not for matches.
    String group = "Drive Tuning";
    chooser.add("Wheel Radius", group, DriveCommands.wheelRadiusCharacterization(drive));
    chooser.add("Drive Feedforward", group, DriveCommands.feedforwardCharacterization(drive));
    chooser.add("SysId Slow Forward", group, drive.sysIdQuasistatic(Direction.FORWARD));
    chooser.add("SysId Slow Reverse", group, drive.sysIdQuasistatic(Direction.REVERSE));
    chooser.add("SysId Fast Forward", group, drive.sysIdDynamic(Direction.FORWARD));
    chooser.add("SysId Fast Reverse", group, drive.sysIdDynamic(Direction.REVERSE));
  }

  /** The auto picked in the Driver Station. */
  public Command getSelected() {
    return chooser.get();
  }

  /** Drives forward slowly for two seconds. It works without knowing where the robot is. */
  private static Command driveForward(Drive drive) {
    return Commands.run(() -> drive.runVelocity(new ChassisVelocities(1.0, 0.0, 0.0)), drive)
        .withTimeout(2.0)
        .finallyDo(drive::stop)
        .withName("Auto_DriveForward");
  }

  /** Drives to a spot, runs the roller for a second, and drives back. */
  private static Command scoreAndReturn(Drive drive, Roller roller) {
    return Commands.sequence(
            Commands.runOnce(() -> drive.setPose(START), drive),
            DriveToPose.driveToPose(drive, SCORE),
            roller.eject().withTimeout(1.0),
            DriveToPose.driveToPose(drive, START))
        .withName("Auto_ScoreAndReturn");
  }
}
