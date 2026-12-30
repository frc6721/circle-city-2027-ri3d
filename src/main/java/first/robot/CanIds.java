package first.robot;

import org.wpilib.hardware.bus.CANPort;

/**
 * Every CAN ID on the robot, in one list.
 *
 * <p>Two devices of the same type must never share an ID on the same port. Keeping the whole list
 * here makes a repeat easy to spot. The starter and the big dumper are different robots, so they
 * may use the same numbers. {@code CanIdsTest} checks for repeats.
 */
public final class CanIds {
  // TODO: Plug the robot's CAN wires into this Systemcore port, or change this to the port you
  // used.
  public static final CANPort DRIVE_BUS = CANPort.CAN_S2;
  public static final CANPort MECHANISM_BUS = CANPort.CAN_S2;

  // These IDs are from Team 6721's 2026 robot (branch "iri", commit e82508c). Swerve IDs are in
  // their DriveConstants.java. The rest are in the CanIds class in their Constants.java.
  // TODO: Before turning on the motors, check every one with the REV Hardware Client.
  public static final int FRONT_LEFT_DRIVE = 8;
  public static final int FRONT_LEFT_TURN = 7;
  public static final int FRONT_RIGHT_DRIVE = 2;
  public static final int FRONT_RIGHT_TURN = 1;
  public static final int BACK_LEFT_DRIVE = 5;
  public static final int BACK_LEFT_TURN = 6;
  public static final int BACK_RIGHT_DRIVE = 4;
  public static final int BACK_RIGHT_TURN = 3;

  /** The gyro, which tells us which way the robot is facing. */
  public static final int PIGEON = 37;

  // Only the starter robot uses these.
  // TODO: Set these to match your mechanism motor controllers.
  public static final int ROLLER = 10;
  public static final int ELEVATOR = 11;
  public static final int ARM = 12;
  public static final int SLIDE = 13;

  // Only the big dumper robot uses these.
  public static final int INTAKE_SLIDE = 11;
  public static final int INTAKE_ROLLER_ONE = 9;
  public static final int INTAKE_ROLLER_TWO = 10;
  public static final int HOPPER = 12;
  public static final int FEEDER_LEFT = 13;
  public static final int FEEDER_RIGHT = 14;
  public static final int FLYWHEEL_LEFT = 20;
  public static final int FLYWHEEL_RIGHT = 21;

  private CanIds() {}
}
