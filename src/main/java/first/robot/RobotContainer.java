// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot;

import first.robot.autos.Autos;
import first.robot.commands.DriveCommands;
import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.drive.DriveConstants.Corners;
import first.robot.subsystems.drive.GyroIOBlank;
import first.robot.subsystems.drive.GyroIOSystemcore;
import first.robot.subsystems.drive.ModuleIOBlank;
import first.robot.subsystems.drive.ModuleIOSim;
import first.robot.subsystems.drive.ModuleIOSpark;
import first.robot.subsystems.roller.Roller;
import first.robot.subsystems.roller.RollerIOBlank;
import first.robot.subsystems.roller.RollerIOSim;
import first.robot.subsystems.roller.RollerIOSpark;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.command2.button.CommandGamepad;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;

/** Creates every subsystem, and connects controller buttons to commands. */
public class RobotContainer {
  private final Drive drive;
  private final Roller roller;
  private final Autos autos;

  private final CommandGamepad controller = new CommandGamepad(0);

  public RobotContainer() {
    switch (Constants.currentMode) {
      case REAL:
        // Real robot: talk to the motors and sensors
        drive =
            new Drive(
                new GyroIOSystemcore(),
                new ModuleIOSpark(Corners.FRONT_LEFT),
                new ModuleIOSpark(Corners.FRONT_RIGHT),
                new ModuleIOSpark(Corners.BACK_LEFT),
                new ModuleIOSpark(Corners.BACK_RIGHT));
        roller = new Roller(new RollerIOSpark());
        break;

      case SIM:
        // Simulated robot: use physics instead of hardware
        drive =
            new Drive(
                new GyroIOBlank(),
                new ModuleIOSim(),
                new ModuleIOSim(),
                new ModuleIOSim(),
                new ModuleIOSim());
        roller = new Roller(new RollerIOSim());
        break;

      default:
        // Log replay: the log file provides the sensor values, so the hardware does nothing
        drive =
            new Drive(
                new GyroIOBlank(),
                new ModuleIOBlank(),
                new ModuleIOBlank(),
                new ModuleIOBlank(),
                new ModuleIOBlank());
        roller = new Roller(new RollerIOBlank());
        break;
    }

    autos = new Autos(drive);
    configureButtonBindings();
  }

  /** Every button on the controller is set up here. */
  private void configureButtonBindings() {
    // DriveCommands ignores small stick movements itself, so turn off the controller's own version
    controller.getGamepad().setLeftXDeadband(0.0);
    controller.getGamepad().setLeftYDeadband(0.0);
    controller.getGamepad().setRightXDeadband(0.0);
    controller.getGamepad().setRightYDeadband(0.0);

    // Left stick moves the robot, right stick turns it
    drive.setDefaultCommand(
        DriveCommands.joystickDrive(
            drive,
            () -> -controller.getLeftY(),
            () -> -controller.getLeftX(),
            () -> -controller.getRightX()));

    // Hold the bottom button (A on Xbox) to face 0 degrees while driving
    controller
        .faceDown()
        .whileTrue(
            DriveCommands.joystickDriveAtAngle(
                drive,
                () -> -controller.getLeftY(),
                () -> -controller.getLeftX(),
                () -> Rotation2d.ZERO));

    // Press the left button (X on Xbox) to turn the wheels into an X, which is hard to push
    controller.faceLeft().onTrue(Commands.runOnce(drive::stopWithX, drive).withName("StopWithX"));

    // Press the right button (B on Xbox) to make the way the robot is facing the new 0 degrees
    controller
        .faceRight()
        .onTrue(
            Commands.runOnce(
                    () ->
                        drive.setPose(
                            new Pose2d(drive.getPose().getTranslation(), Rotation2d.ZERO)),
                    drive)
                .ignoringDisable(true)
                .withName("ResetGyro"));

    // Hold the bumpers to run the roller
    controller.rightBumper().whileTrue(roller.intake());
    controller.leftBumper().whileTrue(roller.eject());
  }

  /** The auto picked in the Driver Station. */
  public Command getAutonomousCommand() {
    return autos.getSelected();
  }
}
