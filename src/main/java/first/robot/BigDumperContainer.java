package first.robot;

import first.robot.autos.BigDumperAutos;
import first.robot.commands.BigDumperCommands;
import first.robot.commands.DriveCommands;
import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.drive.DriveConstants.Corners;
import first.robot.subsystems.drive.GyroIOBlank;
import first.robot.subsystems.drive.GyroIOPigeon2;
import first.robot.subsystems.drive.ModuleIOBlank;
import first.robot.subsystems.drive.ModuleIOSim;
import first.robot.subsystems.drive.ModuleIOSpark;
import first.robot.subsystems.feeder.Feeder;
import first.robot.subsystems.feeder.FeederIOBlank;
import first.robot.subsystems.feeder.FeederIOSim;
import first.robot.subsystems.feeder.FeederIOSpark;
import first.robot.subsystems.flywheel.Flywheel;
import first.robot.subsystems.flywheel.FlywheelIOBlank;
import first.robot.subsystems.flywheel.FlywheelIOSim;
import first.robot.subsystems.flywheel.FlywheelIOSpark;
import first.robot.subsystems.hopper.Hopper;
import first.robot.subsystems.hopper.HopperIOBlank;
import first.robot.subsystems.hopper.HopperIOSim;
import first.robot.subsystems.hopper.HopperIOSpark;
import first.robot.subsystems.intakeroller.IntakeRoller;
import first.robot.subsystems.intakeroller.IntakeRollerIOBlank;
import first.robot.subsystems.intakeroller.IntakeRollerIOSim;
import first.robot.subsystems.intakeroller.IntakeRollerIOSpark;
import first.robot.subsystems.intakeslide.IntakeSlide;
import first.robot.subsystems.intakeslide.IntakeSlideConstants;
import first.robot.subsystems.intakeslide.IntakeSlideIOBlank;
import first.robot.subsystems.intakeslide.IntakeSlideIOSim;
import first.robot.subsystems.intakeslide.IntakeSlideIOSpark;
import first.robot.util.BigDumperView;
import org.wpilib.command2.Command;
import org.wpilib.command2.button.CommandGamepad;

/**
 * The big dumper: a complete robot that collects balls, holds them in a hopper and shoots them.
 *
 * <p>It is based on Team 6721's 2026 robot. To run it, change {@code ROBOT} in {@link Constants}.
 */
public class BigDumperContainer {
  private final Drive drive;
  private final IntakeSlide intakeSlide;
  private final IntakeRoller intakeRoller;
  private final Hopper hopper;
  private final Feeder feeder;
  private final Flywheel flywheel;
  private final BigDumperCommands commands;
  private final BigDumperAutos autos;

  private final CommandGamepad controller = new CommandGamepad(0);

  public BigDumperContainer() {
    this(Constants.currentMode);
  }

  /** The tests use this to run the code for the real motors against simulated ones. */
  BigDumperContainer(Constants.Mode mode) {
    switch (mode) {
      case REAL:
        // Real robot: talk to the motors and sensors
        drive =
            new Drive(
                new GyroIOPigeon2(),
                new ModuleIOSpark(Corners.FRONT_LEFT),
                new ModuleIOSpark(Corners.FRONT_RIGHT),
                new ModuleIOSpark(Corners.BACK_LEFT),
                new ModuleIOSpark(Corners.BACK_RIGHT));
        intakeSlide = new IntakeSlide(new IntakeSlideIOSpark());
        intakeRoller = new IntakeRoller(new IntakeRollerIOSpark());
        hopper = new Hopper(new HopperIOSpark());
        feeder = new Feeder(new FeederIOSpark());
        flywheel = new Flywheel(new FlywheelIOSpark());
        break;

      case SIM:
        // Simulated robot: use physics instead of hardware
        drive =
            new Drive(
                new GyroIOBlank(),
                new ModuleIOSim(Corners.FRONT_LEFT),
                new ModuleIOSim(Corners.FRONT_RIGHT),
                new ModuleIOSim(Corners.BACK_LEFT),
                new ModuleIOSim(Corners.BACK_RIGHT));
        intakeSlide = new IntakeSlide(new IntakeSlideIOSim());
        intakeRoller = new IntakeRoller(new IntakeRollerIOSim());
        hopper = new Hopper(new HopperIOSim());
        feeder = new Feeder(new FeederIOSim());
        flywheel = new Flywheel(new FlywheelIOSim());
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
        intakeSlide = new IntakeSlide(new IntakeSlideIOBlank());
        intakeRoller = new IntakeRoller(new IntakeRollerIOBlank());
        hopper = new Hopper(new HopperIOBlank());
        feeder = new Feeder(new FeederIOBlank());
        flywheel = new Flywheel(new FlywheelIOBlank());
        break;
    }

    commands = new BigDumperCommands(drive, intakeSlide, intakeRoller, hopper, feeder, flywheel);
    autos = new BigDumperAutos(drive, commands);
    autos.addMotorChecks(intakeSlide, intakeRoller, hopper, feeder, flywheel);
    new BigDumperView(drive, intakeSlide, flywheel);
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

    // Hold the right trigger to collect balls, and the left trigger to spit them out
    controller.rightTrigger(0.5).whileTrue(commands.collect());
    controller.leftTrigger(0.5).whileTrue(commands.spit());

    // Press the bottom button (A on Xbox) to bring the intake in, and the right one (B) to slide
    // it out
    controller.faceDown().onTrue(commands.stowIntake());
    controller.faceRight().onTrue(intakeSlide.goToExtension(IntakeSlideConstants.Setpoints.OUT));

    // Hold the right bumper to aim at the hub and shoot
    controller
        .rightBumper()
        .whileTrue(
            commands.aimAndShoot(() -> -controller.getLeftY(), () -> -controller.getLeftX()));

    // Hold the left button (X on Xbox) to shoot at one speed, without aiming
    controller.faceLeft().whileTrue(commands.fixedShot());

    // Aiming gets worse as the wheels slip. To fix it, put the back of the robot against the
    // middle of our side of the hub and press down on the D-pad.
    controller.dpadDown().onTrue(BigDumperAutos.resetToHub(drive).ignoringDisable(true));

    // Point the robot away from the driver, then press left on the D-pad. This fixes driving if
    // "forward" on the stick is not forward for the driver.
    controller
        .dpadLeft()
        .onTrue(
            DriveCommands.resetForward(drive).ignoringDisable(true).withName("Drive_ResetForward"));
  }

  /** The auto picked in the Driver Station. */
  public Command getAutonomousCommand() {
    return autos.getSelected();
  }
}
