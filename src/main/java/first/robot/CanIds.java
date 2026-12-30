package first.robot;

import org.wpilib.hardware.bus.CANPort;

/**
 * Every CAN ID on the robot, in one list.
 *
 * <p>Two devices of the same type must never share an ID on the same port. Keeping the whole list
 * here makes a repeat easy to spot. Set the ID on each device to match using the REV Hardware
 * Client.
 */
public final class CanIds {
  // TODO: Set these to the Systemcore CAN ports your wires are plugged into.
  public static final CANPort DRIVE_BUS = CANPort.CAN_S2;
  public static final CANPort MECHANISM_BUS = CANPort.CAN_S2;

  // TODO: Set these to match your swerve motor controllers.
  public static final int FRONT_LEFT_DRIVE = 1;
  public static final int FRONT_LEFT_TURN = 2;
  public static final int FRONT_RIGHT_DRIVE = 3;
  public static final int FRONT_RIGHT_TURN = 4;
  public static final int BACK_LEFT_DRIVE = 5;
  public static final int BACK_LEFT_TURN = 6;
  public static final int BACK_RIGHT_DRIVE = 7;
  public static final int BACK_RIGHT_TURN = 8;

  // TODO: Set these to match your mechanism motor controllers.
  public static final int ROLLER = 10;
  public static final int ELEVATOR = 11;
  public static final int ARM = 12;
  public static final int SLIDE = 13;

  // Only the big dumper robot uses these.
  // TODO: Set these to match your big dumper motor controllers.
  public static final int INTAKE_SLIDE = 20;
  public static final int INTAKE_ROLLER_ONE = 21;
  public static final int INTAKE_ROLLER_TWO = 22;
  public static final int HOPPER = 23;
  public static final int FEEDER_LEFT = 24;
  public static final int FEEDER_RIGHT = 25;
  public static final int FLYWHEEL_LEFT = 26;
  public static final int FLYWHEEL_RIGHT = 27;

  private CanIds() {}
}
