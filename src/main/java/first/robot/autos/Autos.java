package first.robot.autos;

import first.robot.commands.DriveCommands;
import first.robot.subsystems.drive.Drive;
import first.robot.util.OpModeChooser;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.command2.sysid.SysIdRoutine.Direction;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.kinematics.ChassisVelocities;

/** The list of autos. Pick one in the Driver Station. */
public class Autos {
  private final OpModeChooser<Command> chooser = new OpModeChooser<>(RobotMode.AUTONOMOUS);

  public Autos(Drive drive) {
    // The default does nothing, so the robot never moves by surprise
    chooser.addDefault("Do Nothing", Commands.none().withName("DoNothing"));
    chooser.add("Drive Forward", driveForward(drive));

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
}
