package first.robot.autos;

import first.robot.CanIds;
import first.robot.subsystems.drive.Drive;
import first.robot.subsystems.drive.DriveConstants.Corner;
import first.robot.subsystems.drive.DriveConstants.Corners;
import first.robot.subsystems.feeder.Feeder;
import first.robot.subsystems.flywheel.Flywheel;
import first.robot.subsystems.hopper.Hopper;
import first.robot.subsystems.intakeroller.IntakeRoller;
import first.robot.subsystems.intakeslide.IntakeSlide;
import first.robot.util.OpModeChooser;
import org.wpilib.command2.Command;

/**
 * Turns one motor at a time, slowly, to check that it is the right motor and turns the right way.
 * Two motors that share a shaft turn together. Pick a check from the autos in the Driver Station.
 *
 * <p>Only use these with the robot on blocks. docs/validation/test-plan.md has the steps.
 */
public final class MotorChecks {
  private static final String GROUP = "Motor Check";
  private static final double VOLTS = 1.0;
  private static final double SECONDS = 2.0;

  /** The slide stops sooner, so it doesn't reach the end of its track. */
  private static final double SLIDE_SECONDS = 0.5;

  public static void addTo(
      OpModeChooser<Command> chooser,
      Drive drive,
      IntakeSlide intakeSlide,
      IntakeRoller intakeRoller,
      Hopper hopper,
      Feeder feeder,
      Flywheel flywheel) {
    String[] names = {"Front Left", "Front Right", "Back Left", "Back Right"};
    Corner[] corners = {
      Corners.FRONT_LEFT, Corners.FRONT_RIGHT, Corners.BACK_LEFT, Corners.BACK_RIGHT
    };
    for (int i = 0; i < 4; i++) {
      add(
          chooser,
          "Motor " + corners[i].turnCanId() + " " + names[i] + " Steering",
          drive.checkTurnMotor(i, VOLTS).withTimeout(SECONDS));
      add(
          chooser,
          "Motor " + corners[i].driveCanId() + " " + names[i] + " Drive",
          drive.checkDriveMotor(i, VOLTS).withTimeout(SECONDS));
    }
    add(
        chooser,
        "Motor " + CanIds.INTAKE_SLIDE + " Intake Slide",
        intakeSlide.checkMotor(VOLTS).withTimeout(SLIDE_SECONDS));
    add(
        chooser,
        "Motors " + CanIds.INTAKE_ROLLER_ONE + "+" + CanIds.INTAKE_ROLLER_TWO + " Intake Rollers",
        intakeRoller.checkMotor(VOLTS).withTimeout(SECONDS));
    add(
        chooser,
        "Motor " + CanIds.HOPPER + " Hopper",
        hopper.checkMotor(VOLTS).withTimeout(SECONDS));
    add(
        chooser,
        "Motors " + CanIds.FEEDER_LEFT + "+" + CanIds.FEEDER_RIGHT + " Feeder",
        feeder.checkMotor(VOLTS).withTimeout(SECONDS));
    add(
        chooser,
        "Motors " + CanIds.FLYWHEEL_LEFT + "+" + CanIds.FLYWHEEL_RIGHT + " Flywheel",
        flywheel.checkMotor(VOLTS).withTimeout(SECONDS));
  }

  private static void add(OpModeChooser<Command> chooser, String name, Command command) {
    chooser.add(name, GROUP, command.withName("MotorCheck"));
  }

  private MotorChecks() {}
}
